package com.videomix.android.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.opengl.GLES20
import android.opengl.GLUtils
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import com.videomix.android.domain.ChromaKeySettings
import com.videomix.android.domain.EditorLayer
import com.videomix.android.domain.Keyframe
import com.videomix.android.domain.LayerBlendMode
import com.videomix.android.domain.sampleKeyframes
import java.io.IOException

private const val GLSL_APPLY_BLEND_MODE = """
    float blendColorBurnCh(float base, float blend) {
        return blend <= 0.001 ? 0.0 : max(0.0, 1.0 - (1.0 - base) / blend);
    }
    float blendColorDodgeCh(float base, float blend) {
        return blend >= 0.999 ? 1.0 : min(1.0, base / (1.0 - blend));
    }
    float blendSoftLightCh(float base, float blend) {
        float b = clamp(base, 0.0, 1.0);
        return blend < 0.5
            ? b - (1.0 - 2.0 * blend) * b * (1.0 - b)
            : b + (2.0 * blend - 1.0) * (sqrt(b) - b);
    }
    float blendHardLightCh(float base, float blend) {
        return blend < 0.5
            ? 2.0 * base * blend
            : 1.0 - 2.0 * (1.0 - base) * (1.0 - blend);
    }
    vec3 applyBlendMode(vec3 base, vec3 blend, int mode) {
        if (mode == 1) return base * blend;
        if (mode == 2) return 1.0 - (1.0 - base) * (1.0 - blend);
        if (mode == 3) {
            return vec3(
                base.r < 0.5 ? 2.0 * base.r * blend.r : 1.0 - 2.0 * (1.0 - base.r) * (1.0 - blend.r),
                base.g < 0.5 ? 2.0 * base.g * blend.g : 1.0 - 2.0 * (1.0 - base.g) * (1.0 - blend.g),
                base.b < 0.5 ? 2.0 * base.b * blend.b : 1.0 - 2.0 * (1.0 - base.b) * (1.0 - blend.b)
            );
        }
        if (mode == 4) return min(base, blend);
        if (mode == 5) return max(base, blend);
        if (mode == 6) return min(vec3(1.0), base + blend);
        if (mode == 7) return vec3(
            blendColorBurnCh(base.r, blend.r),
            blendColorBurnCh(base.g, blend.g),
            blendColorBurnCh(base.b, blend.b)
        );
        if (mode == 8) return vec3(
            blendColorDodgeCh(base.r, blend.r),
            blendColorDodgeCh(base.g, blend.g),
            blendColorDodgeCh(base.b, blend.b)
        );
        if (mode == 9) return vec3(
            blendSoftLightCh(base.r, blend.r),
            blendSoftLightCh(base.g, blend.g),
            blendSoftLightCh(base.b, blend.b)
        );
        if (mode == 10) return vec3(
            blendHardLightCh(base.r, blend.r),
            blendHardLightCh(base.g, blend.g),
            blendHardLightCh(base.b, blend.b)
        );
        if (mode == 11) return abs(base - blend);
        if (mode == 12) return base + blend - 2.0 * base * blend;
        return blend;
    }
"""

/**
 * Hardware-accelerated OpenGL ES 2.0 Media3 effect that applies:
 * 1) Real-time Chroma Key / Green & Blue Screen removal with similarity, edge feathering,
 *    and true green/blue SPILL SUPPRESSION around foreground edges.
 * 2) Optional background IMAGE replacement texture (GL_TEXTURE_2D) or solid canvas color.
 * 3) Per-frame keyframe Opacity animation blending cleanly toward the background.
 */
@UnstableApi
class ChromaKeyAndOpacityEffect(
    private val chromaKey: ChromaKeySettings,
    private val keyframes: List<Keyframe>,
    private val backgroundColorHex: Long,
    private val blendMode: LayerBlendMode = LayerBlendMode.NORMAL
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return ChromaKeyAndOpacityShaderProgram(
            context = context,
            useHdr = useHdr,
            chromaKey = chromaKey,
            keyframes = keyframes,
            backgroundColorHex = backgroundColorHex,
            blendMode = blendMode
        )
    }

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean {
        val hasOpacityKf = keyframes.any { it.opacity < 0.995f }
        val hasBlend = blendMode != LayerBlendMode.NORMAL
        return !chromaKey.enabled && !hasOpacityKf && !hasBlend
    }
}

@UnstableApi
private class ChromaKeyAndOpacityShaderProgram(
    context: Context,
    useHdr: Boolean,
    private val chromaKey: ChromaKeySettings,
    private val keyframes: List<Keyframe>,
    backgroundColorHex: Long,
    private val blendMode: LayerBlendMode
) : BaseGlShaderProgram(useHdr, /* inputTexturePoolCapacity= */ 1) {

    private val glProgram: GlProgram
    private val bgR: Float
    private val bgG: Float
    private val bgB: Float
    private val keyR: Float
    private val keyG: Float
    private val keyB: Float
    private var bgTexId: Int = -1
    private var bgTexW: Int = 0
    private var bgTexH: Int = 0
    private var lastVideoBucket: Long = Long.MIN_VALUE
    private var bgVideoSampler: VideoFrameSampler? = null
    private var hasBgMedia: Boolean = false

    init {
        val bgInt = backgroundColorHex.toInt()
        bgR = Color.red(bgInt) / 255f
        bgG = Color.green(bgInt) / 255f
        bgB = Color.blue(bgInt) / 255f

        val keyInt = chromaKey.keyColorHex.toInt()
        keyR = Color.red(keyInt) / 255f
        keyG = Color.green(keyInt) / 255f
        keyB = Color.blue(keyInt) / 255f

        try {
            glProgram = GlProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        } catch (e: IOException) {
            throw VideoFrameProcessingException(e)
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e)
        }

        glProgram.setBufferAttribute(
            "aFramePosition",
            GlUtil.getNormalizedCoordinateBounds(),
            GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
        )

        val bgVideoUri = chromaKey.backgroundVideoUri
        val bgImageUri = chromaKey.backgroundImageUri
        if (chromaKey.enabled && !bgVideoUri.isNullOrBlank()) {
            val sampler = VideoFrameSampler(context.applicationContext, bgVideoUri, maxDimension = 720, cacheCapacity = 4)
            bgVideoSampler = sampler
            val firstFrame = sampler.frameAt(0L, loop = true, exactScrub = true)
            if (firstFrame != null) {
                uploadTexture(firstFrame)
                hasBgMedia = true
                lastVideoBucket = 0L
            }
        } else if (chromaKey.enabled && !bgImageUri.isNullOrBlank()) {
            val loadedBg: Bitmap? = OverlayRenderer.decodeScaledBitmap(context, Uri.parse(bgImageUri), 1080)
            if (loadedBg != null) {
                try {
                    uploadTexture(loadedBg)
                    hasBgMedia = true
                } finally {
                    loadedBg.recycle()
                }
            }
        }
    }

    private fun uploadTexture(bitmap: Bitmap) {
        if (bgTexId == -1) {
            val tex = IntArray(1)
            GLES20.glGenTextures(1, tex, 0)
            bgTexId = tex[0]
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, bgTexId)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
            bgTexW = bitmap.width
            bgTexH = bitmap.height
        } else {
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, bgTexId)
            if (bgTexW == bitmap.width && bgTexH == bitmap.height) {
                GLUtils.texSubImage2D(GLES20.GL_TEXTURE_2D, 0, 0, 0, bitmap)
            } else {
                GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
                bgTexW = bitmap.width
                bgTexH = bitmap.height
            }
        }
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        return Size(inputWidth, inputHeight)
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        try {
            val timeMs = (presentationTimeUs / 1000L).coerceAtLeast(0L)
            val opacity = if (keyframes.isNotEmpty()) {
                sampleKeyframes(keyframes, timeMs).opacity.coerceIn(0f, 1f)
            } else {
                1f
            }

            // Update moving background video texture cleanly on 40ms (~25 FPS) frame boundaries
            val videoSampler = bgVideoSampler
            if (chromaKey.enabled && videoSampler != null) {
                val bucket = timeMs / 40L
                if (bucket != lastVideoBucket) {
                    lastVideoBucket = bucket
                    val frame = videoSampler.frameAt(timeMs, loop = true, exactScrub = false)
                    if (frame != null && !frame.isRecycled) {
                        uploadTexture(frame)
                        hasBgMedia = true
                    }
                }
            }

            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            if (hasBgMedia && bgTexId != -1) {
                glProgram.setSamplerTexIdUniform("uBgSampler", bgTexId, 1)
            } else {
                glProgram.setSamplerTexIdUniform("uBgSampler", inputTexId, 1)
            }
            glProgram.setIntUniform("uChromaEnabled", if (chromaKey.enabled) 1 else 0)
            glProgram.setIntUniform("uHasBgImage", if (hasBgMedia && bgTexId != -1) 1 else 0)
            glProgram.setFloatsUniform("uKeyColor", floatArrayOf(keyR, keyG, keyB))
            glProgram.setFloatsUniform("uBgColor", floatArrayOf(bgR, bgG, bgB))
            val edge0 = (chromaKey.similarity + chromaKey.tolerance * 0.5f).coerceIn(0.05f, 0.90f)
            val featherSpan = (chromaKey.smoothness + chromaKey.feathering * 0.5f).coerceIn(0.01f, 0.60f)
            glProgram.setFloatUniform("uSimilarity", edge0)
            glProgram.setFloatUniform("uSmoothness", featherSpan)
            glProgram.setFloatUniform("uSpill", chromaKey.spillSuppression.coerceIn(0f, 1f))
            val detailGamma = Math.pow(2.0, ((0.5f - chromaKey.detailCurve.coerceIn(0f, 1f)) * 2.2f).toDouble()).toFloat()
            glProgram.setFloatUniform("uDetailGamma", detailGamma)
            glProgram.setIntUniform("uShowMask", if (chromaKey.showMask) 1 else 0)
            glProgram.setFloatUniform("uOpacity", opacity)
            glProgram.setIntUniform("uBlendMode", blendMode.glModeId)
            glProgram.bindAttributesAndUniforms()

            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e, presentationTimeUs)
        }
    }

    override fun release() {
        super.release()
        bgVideoSampler?.release()
        bgVideoSampler = null
        if (bgTexId != -1) {
            runCatching { GLES20.glDeleteTextures(1, intArrayOf(bgTexId), 0) }
            bgTexId = -1
        }
        try {
            glProgram.delete()
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e)
        }
    }

    companion object {
        private const val VERTEX_SHADER = """
            attribute vec4 aFramePosition;
            varying vec2 vTexSamplingCoord;
            void main() {
                gl_Position = aFramePosition;
                vTexSamplingCoord = vec2(aFramePosition.x * 0.5 + 0.5, aFramePosition.y * 0.5 + 0.5);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexSampler;
            uniform sampler2D uBgSampler;
            uniform int uChromaEnabled;
            uniform int uHasBgImage;
            uniform vec3 uKeyColor;
            uniform vec3 uBgColor;
            uniform float uSimilarity;
            uniform float uSmoothness;
            uniform float uSpill;
            uniform float uDetailGamma;
            uniform int uShowMask;
            uniform float uOpacity;
            uniform int uBlendMode;
            varying vec2 vTexSamplingCoord;

            vec2 rgbToCbCr(vec3 c) {
                float cb = -0.168736 * c.r - 0.331264 * c.g + 0.5 * c.b;
                float cr =  0.5 * c.r - 0.418688 * c.g - 0.081312 * c.b;
                return vec2(cb, cr);
            }

            $GLSL_APPLY_BLEND_MODE

            void main() {
                vec4 src = texture2D(uTexSampler, vTexSamplingCoord);
                vec3 fg = src.rgb;
                vec3 bg = uHasBgImage == 1
                    ? texture2D(uBgSampler, vec2(vTexSamplingCoord.x, 1.0 - vTexSamplingCoord.y)).rgb
                    : uBgColor;

                float alpha = uOpacity;
                if (uChromaEnabled == 1) {
                    vec2 srcCC = rgbToCbCr(fg);
                    vec2 keyCC = rgbToCbCr(uKeyColor);
                    float dist = distance(srcCC, keyCC);
                    float rawMask = smoothstep(uSimilarity, uSimilarity + uSmoothness, dist);
                    float keyMask = pow(clamp(rawMask, 0.0, 1.0), uDetailGamma);
                    if (uShowMask == 1) {
                        gl_FragColor = vec4(vec3(keyMask), 1.0);
                        return;
                    }
                    alpha *= keyMask;

                    // Spill suppression: clamp dominant key channel reflection around edges
                    if (uSpill > 0.01) {
                        float edgeWeight = uSpill * (1.0 - clamp((dist - uSimilarity) / (uSmoothness * 2.5 + 0.05), 0.0, 1.0));
                        if (uKeyColor.g > uKeyColor.r && uKeyColor.g > uKeyColor.b) {
                            float avgRB = (fg.r + fg.b) * 0.5;
                            if (fg.g > avgRB) {
                                fg.g = mix(fg.g, avgRB, edgeWeight);
                            }
                        } else if (uKeyColor.b > uKeyColor.r && uKeyColor.b > uKeyColor.g) {
                            float avgRG = (fg.r + fg.g) * 0.5;
                            if (fg.b > avgRG) {
                                fg.b = mix(fg.b, avgRG, edgeWeight);
                            }
                        }
                    }
                }
                vec3 blended = applyBlendMode(bg, fg, uBlendMode);
                vec3 outRgb = mix(bg, blended, clamp(alpha, 0.0, 1.0));
                gl_FragColor = vec4(outRgb, 1.0);
            }
        """
    }
}

/**
 * Per-layer OpenGL ES 2.0 blend shader for Media3 export.
 * Reads the real video + previously composited layers from [inputTexId] and blends a single
 * [EditorLayer] rendered at exact 40ms buckets using un-premultiplied straight RGB so anti-aliased
 * Arabic text, stickers, and brush strokes never produce dark halos.
 */
@UnstableApi
class BlendedLayerGlEffect(
    private val layer: EditorLayer,
    private val importedFonts: List<ImportedFontRecord>,
    private val clipOffsetMs: Long,
    private val canvasWidth: Int,
    private val canvasHeight: Int
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return BlendedLayerShaderProgram(
            context = context.applicationContext,
            useHdr = useHdr,
            layer = layer,
            importedFonts = importedFonts,
            clipOffsetMs = clipOffsetMs,
            canvasWidth = canvasWidth,
            canvasHeight = canvasHeight
        )
    }

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean {
        return !layer.visible || layer.endMs <= layer.startMs
    }
}

@UnstableApi
private class BlendedLayerShaderProgram(
    private val context: Context,
    useHdr: Boolean,
    private val layer: EditorLayer,
    private val importedFonts: List<ImportedFontRecord>,
    private val clipOffsetMs: Long,
    private val canvasWidth: Int,
    private val canvasHeight: Int
) : BaseGlShaderProgram(useHdr, /* inputTexturePoolCapacity= */ 1) {

    private val glProgram: GlProgram
    private val singleLayerList = listOf(layer)
    private var layerTexId: Int = -1
    private var layerTexW: Int = 0
    private var layerTexH: Int = 0
    private var lastBucket: Long = Long.MIN_VALUE
    private var hasLayerTexture: Boolean = false

    init {
        try {
            glProgram = GlProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        } catch (e: IOException) {
            throw VideoFrameProcessingException(e)
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e)
        }
        glProgram.setBufferAttribute(
            "aFramePosition",
            GlUtil.getNormalizedCoordinateBounds(),
            GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
        )
    }

    private fun uploadLayerBitmap(bitmap: Bitmap) {
        if (layerTexId == -1) {
            val tex = IntArray(1)
            GLES20.glGenTextures(1, tex, 0)
            layerTexId = tex[0]
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, layerTexId)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
            layerTexW = bitmap.width
            layerTexH = bitmap.height
        } else {
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, layerTexId)
            if (layerTexW == bitmap.width && layerTexH == bitmap.height) {
                GLUtils.texSubImage2D(GLES20.GL_TEXTURE_2D, 0, 0, 0, bitmap)
            } else {
                GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
                layerTexW = bitmap.width
                layerTexH = bitmap.height
            }
        }
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        return Size(inputWidth, inputHeight)
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        try {
            val timelineMs = clipOffsetMs + (presentationTimeUs / 1000L).coerceAtLeast(0L)
            val active = layer.visible && timelineMs in layer.startMs..layer.endMs
            if (active) {
                val bucket = timelineMs / 40L
                if (bucket != lastBucket || !hasLayerTexture) {
                    lastBucket = bucket
                    val bmp = LayersOverlayRenderer.renderLayersBitmap(
                        context = context,
                        layers = singleLayerList,
                        importedFonts = importedFonts,
                        timelineMs = timelineMs,
                        width = canvasWidth,
                        height = canvasHeight
                    )
                    try {
                        if (!bmp.isRecycled) {
                            uploadLayerBitmap(bmp)
                            hasLayerTexture = true
                        }
                    } finally {
                        if (!bmp.isRecycled) bmp.recycle()
                    }
                }
            }

            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            val bindLayer = active && hasLayerTexture && layerTexId != -1
            glProgram.setSamplerTexIdUniform("uLayerSampler", if (bindLayer) layerTexId else inputTexId, 1)
            glProgram.setIntUniform("uHasLayer", if (bindLayer) 1 else 0)
            glProgram.setIntUniform("uBlendMode", layer.blendMode.glModeId)
            glProgram.bindAttributesAndUniforms()

            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e, presentationTimeUs)
        }
    }

    override fun release() {
        super.release()
        if (layerTexId != -1) {
            runCatching { GLES20.glDeleteTextures(1, intArrayOf(layerTexId), 0) }
            layerTexId = -1
        }
        hasLayerTexture = false
        try {
            glProgram.delete()
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e)
        }
    }

    companion object {
        private const val VERTEX_SHADER = """
            attribute vec4 aFramePosition;
            varying vec2 vTexSamplingCoord;
            void main() {
                gl_Position = aFramePosition;
                vTexSamplingCoord = vec2(aFramePosition.x * 0.5 + 0.5, aFramePosition.y * 0.5 + 0.5);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexSampler;
            uniform sampler2D uLayerSampler;
            uniform int uHasLayer;
            uniform int uBlendMode;
            varying vec2 vTexSamplingCoord;

            $GLSL_APPLY_BLEND_MODE

            void main() {
                vec4 base = texture2D(uTexSampler, vTexSamplingCoord);
                if (uHasLayer == 0) {
                    gl_FragColor = base;
                    return;
                }
                // Flip Y to align Android ARGB_8888 Bitmap rows with OpenGL texture coordinates
                vec4 layerPx = texture2D(uLayerSampler, vec2(vTexSamplingCoord.x, 1.0 - vTexSamplingCoord.y));
                float a = clamp(layerPx.a, 0.0, 1.0);
                if (a <= 0.001) {
                    gl_FragColor = base;
                    return;
                }
                // Un-premultiply RGB so anti-aliased Arabic text/strokes blend without dark halos
                vec3 straightFg = clamp(layerPx.rgb / a, 0.0, 1.0);
                vec3 blended = applyBlendMode(base.rgb, straightFg, uBlendMode);
                vec3 outRgb = mix(base.rgb, blended, a);
                gl_FragColor = vec4(outRgb, base.a);
            }
        """
    }
}

/**
 * Hardware-accelerated OpenGL ES 2.0 Media3 effect that fits the full source video frame
 * inside (targetWidth x targetHeight) over a live blurred cover/crop background derived
 * directly from the EXACT same input frame — 100% frame-synced, zero extra decoders or files.
 */
@UnstableApi
class BlurredCanvasBackgroundEffect(
    private val targetWidth: Int,
    private val targetHeight: Int,
    private val blurStrength: Float = 16f,
    private val paddingFraction: Float = 0f
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return BlurredCanvasBackgroundShaderProgram(
            useHdr = useHdr,
            targetWidth = targetWidth,
            targetHeight = targetHeight,
            blurStrength = blurStrength,
            paddingFraction = paddingFraction
        )
    }

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean = false
}

@UnstableApi
private class BlurredCanvasBackgroundShaderProgram(
    useHdr: Boolean,
    private val targetWidth: Int,
    private val targetHeight: Int,
    private val blurStrength: Float,
    private val paddingFraction: Float
) : BaseGlShaderProgram(useHdr, /* inputTexturePoolCapacity= */ 1) {

    private val glProgram: GlProgram
    private var fitScaleX = 1f
    private var fitScaleY = 1f
    private var coverScaleX = 1f
    private var coverScaleY = 1f

    init {
        try {
            glProgram = GlProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        } catch (e: IOException) {
            throw VideoFrameProcessingException(e)
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e)
        }
        glProgram.setBufferAttribute(
            "aFramePosition",
            GlUtil.getNormalizedCoordinateBounds(),
            GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
        )
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        val outW = targetWidth.coerceAtLeast(2)
        val outH = targetHeight.coerceAtLeast(2)
        val inW = inputWidth.coerceAtLeast(1).toFloat()
        val inH = inputHeight.coerceAtLeast(1).toFloat()
        val srcAspect = inW / inH
        val dstAspect = outW.toFloat() / outH.toFloat()
        val padFactor = (1f - paddingFraction.coerceIn(0f, 0.2f) * 2f).coerceIn(0.6f, 1f)

        // Foreground FIT rect normalized around center (0.5, 0.5)
        if (srcAspect > dstAspect) {
            fitScaleX = 1f * padFactor
            fitScaleY = (dstAspect / srcAspect) * padFactor
        } else {
            fitScaleX = (srcAspect / dstAspect) * padFactor
            fitScaleY = 1f * padFactor
        }

        // Background COVER/CROP UV scaling (maps output UV [0..1] into centered slice of input UV)
        if (srcAspect > dstAspect) {
            coverScaleX = dstAspect / srcAspect
            coverScaleY = 1f
        } else {
            coverScaleX = 1f
            coverScaleY = srcAspect / dstAspect
        }
        return Size(outW, outH)
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        try {
            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            glProgram.setFloatsUniform("uFitScale", floatArrayOf(fitScaleX, fitScaleY))
            glProgram.setFloatsUniform("uCoverScale", floatArrayOf(coverScaleX, coverScaleY))
            val radius = (blurStrength.coerceIn(1f, 30f) / 30f) * 0.022f + 0.004f
            glProgram.setFloatsUniform("uTexelBlur", floatArrayOf(radius, radius * (targetWidth.toFloat() / targetHeight.coerceAtLeast(1).toFloat())))
            glProgram.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e, presentationTimeUs)
        }
    }

    override fun release() {
        super.release()
        try {
            glProgram.delete()
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e)
        }
    }

    companion object {
        private const val VERTEX_SHADER = """
            attribute vec4 aFramePosition;
            varying vec2 vTexSamplingCoord;
            void main() {
                gl_Position = aFramePosition;
                vTexSamplingCoord = vec2(aFramePosition.x * 0.5 + 0.5, aFramePosition.y * 0.5 + 0.5);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexSampler;
            uniform vec2 uFitScale;
            uniform vec2 uCoverScale;
            uniform vec2 uTexelBlur;
            varying vec2 vTexSamplingCoord;

            vec4 sampleBlurred(vec2 uv) {
                vec2 d = uTexelBlur;
                vec4 sum = texture2D(uTexSampler, uv) * 0.22;
                sum += texture2D(uTexSampler, clamp(uv + vec2( d.x,  0.0), 0.0, 1.0)) * 0.11;
                sum += texture2D(uTexSampler, clamp(uv + vec2(-d.x,  0.0), 0.0, 1.0)) * 0.11;
                sum += texture2D(uTexSampler, clamp(uv + vec2( 0.0,  d.y), 0.0, 1.0)) * 0.11;
                sum += texture2D(uTexSampler, clamp(uv + vec2( 0.0, -d.y), 0.0, 1.0)) * 0.11;
                sum += texture2D(uTexSampler, clamp(uv + vec2( d.x * 1.4,  d.y * 1.4), 0.0, 1.0)) * 0.085;
                sum += texture2D(uTexSampler, clamp(uv + vec2(-d.x * 1.4,  d.y * 1.4), 0.0, 1.0)) * 0.085;
                sum += texture2D(uTexSampler, clamp(uv + vec2( d.x * 1.4, -d.y * 1.4), 0.0, 1.0)) * 0.085;
                sum += texture2D(uTexSampler, clamp(uv + vec2(-d.x * 1.4, -d.y * 1.4), 0.0, 1.0)) * 0.085;
                return sum;
            }

            void main() {
                vec2 centered = vTexSamplingCoord - vec2(0.5);
                vec2 fgUv = centered / max(uFitScale, vec2(0.001)) + vec2(0.5);
                if (fgUv.x >= 0.0 && fgUv.x <= 1.0 && fgUv.y >= 0.0 && fgUv.y <= 1.0) {
                    gl_FragColor = texture2D(uTexSampler, fgUv);
                } else {
                    vec2 bgUv = centered * uCoverScale + vec2(0.5);
                    bgUv = clamp(bgUv, 0.0, 1.0);
                    vec4 blurred = sampleBlurred(bgUv);
                    // Gentle dim so the sharp foreground video separates crisply
                    gl_FragColor = vec4(blurred.rgb * 0.86, 1.0);
                }
            }
        """
    }
}

/**
 * Hardware-accelerated OpenGL ES 2.0 shader implementing REAL visual effects
 * (no fake translucent white washes!) for Media3 export:
 * Gaussian-style Blur, Mosaic Pixelate, RGB Split, Glitch, VHS, Ripple, Wave Warp,
 * Fisheye, Mirror Warp, Slice, Magnifier, Sobel Outline, 5-tap Sharpen, Film Grain,
 * Vignette, Glow, Light Flash, Color Invert, Color Isolation, Auto HDR, Good Vibes,
 * Shape Mask, and Linear Mask.
 */
@UnstableApi
class VisualEffectsGlEffect(
    private val activeEffects: Set<com.videomix.android.domain.EditorEffect>,
    private val intensity: Float,
    private val blockScale: Float,
    private val speed: Float,
    private val accentColorHex: Long,
    private val fullFrameBlurStrength: Float = 0f,
    private val vignetteEnabled: Boolean = false,
    private val vignetteIntensity: Float = 0.55f
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram =
        VisualEffectsShaderProgram(
            useHdr = useHdr,
            activeEffects = activeEffects,
            intensity = intensity.coerceIn(0f, 1f),
            blockScale = blockScale.coerceIn(0.1f, 1f),
            speed = speed.coerceIn(0.2f, 3.0f),
            accentColorHex = accentColorHex,
            fullFrameBlurStrength = fullFrameBlurStrength.coerceIn(0f, 30f),
            vignetteEnabled = vignetteEnabled,
            vignetteIntensity = vignetteIntensity.coerceIn(0f, 1f)
        )

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean {
        return activeEffects.isEmpty() && fullFrameBlurStrength <= 0.5f && !vignetteEnabled
    }
}

@UnstableApi
private class VisualEffectsShaderProgram(
    useHdr: Boolean,
    private val activeEffects: Set<com.videomix.android.domain.EditorEffect>,
    private val intensity: Float,
    private val blockScale: Float,
    private val speed: Float,
    accentColorHex: Long,
    private val fullFrameBlurStrength: Float,
    private val vignetteEnabled: Boolean,
    private val vignetteIntensity: Float
) : BaseGlShaderProgram(useHdr, /* inputTexturePoolCapacity= */ 1) {

    private val glProgram: GlProgram
    private var frameW = 1280f
    private var frameH = 720f
    private val accR: Float
    private val accG: Float
    private val accB: Float

    init {
        val c = accentColorHex.toInt()
        accR = Color.red(c) / 255f
        accG = Color.green(c) / 255f
        accB = Color.blue(c) / 255f
        try {
            glProgram = GlProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        } catch (e: IOException) {
            throw VideoFrameProcessingException(e)
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e)
        }
        glProgram.setBufferAttribute(
            "aFramePosition",
            GlUtil.getNormalizedCoordinateBounds(),
            GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
        )
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        frameW = inputWidth.coerceAtLeast(2).toFloat()
        frameH = inputHeight.coerceAtLeast(2).toFloat()
        return Size(inputWidth, inputHeight)
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        try {
            val sec = (presentationTimeUs / 1_000_000.0).toFloat() * speed
            val hasBlur = activeEffects.contains(com.videomix.android.domain.EditorEffect.BLUR) || fullFrameBlurStrength > 0.5f
            val blurAmt = if (fullFrameBlurStrength > 0.5f) {
                (fullFrameBlurStrength / 30f).coerceIn(0.05f, 1f)
            } else {
                (intensity * 0.65f + blockScale * 0.35f).coerceIn(0f, 1f)
            }
            val hasPixelate = activeEffects.contains(com.videomix.android.domain.EditorEffect.PIXELATE)
            val hasRgb = activeEffects.contains(com.videomix.android.domain.EditorEffect.RGB_SPLIT)
            val hasGlitch = activeEffects.contains(com.videomix.android.domain.EditorEffect.GLITCH)
            val hasVhs = activeEffects.contains(com.videomix.android.domain.EditorEffect.VHS)
            val hasRipple = activeEffects.contains(com.videomix.android.domain.EditorEffect.RIPPLE)
            val hasWave = activeEffects.contains(com.videomix.android.domain.EditorEffect.WAVE_WARP)
            val hasFisheye = activeEffects.contains(com.videomix.android.domain.EditorEffect.FISHEYE)
            val hasMirrorWarp = activeEffects.contains(com.videomix.android.domain.EditorEffect.MIRROR_WARP)
            val hasSlice = activeEffects.contains(com.videomix.android.domain.EditorEffect.SLICE)
            val hasMag = activeEffects.contains(com.videomix.android.domain.EditorEffect.MAGNIFIER)
            val hasOutline = activeEffects.contains(com.videomix.android.domain.EditorEffect.OUTLINE)
            val hasSharpen = activeEffects.contains(com.videomix.android.domain.EditorEffect.SHARPEN)
            val hasGrain = activeEffects.contains(com.videomix.android.domain.EditorEffect.FILM_GRAIN)
            val hasGlow = activeEffects.contains(com.videomix.android.domain.EditorEffect.GLOW)
            val hasVig = vignetteEnabled || activeEffects.contains(com.videomix.android.domain.EditorEffect.VIGNETTE)
            val vigAmt = maxOf(
                if (vignetteEnabled) vignetteIntensity else 0f,
                if (activeEffects.contains(com.videomix.android.domain.EditorEffect.VIGNETTE)) intensity else 0f
            )
            val hasShapeMask = activeEffects.contains(com.videomix.android.domain.EditorEffect.SHAPE_MASK)
            val hasLinearMask = activeEffects.contains(com.videomix.android.domain.EditorEffect.LINEAR_MASK)
            val hasLightFlash = activeEffects.contains(com.videomix.android.domain.EditorEffect.LIGHT_FLASH)
            // Open-source GitHub GLSL shader library flags
            val hasHalftone = activeEffects.contains(com.videomix.android.domain.EditorEffect.HALFTONE)
            val hasCrosshatch = activeEffects.contains(com.videomix.android.domain.EditorEffect.CROSSHATCH)
            val hasSwirl = activeEffects.contains(com.videomix.android.domain.EditorEffect.SWIRL)
            val hasKaleidoscope = activeEffects.contains(com.videomix.android.domain.EditorEffect.KALEIDOSCOPE)
            val hasEmboss = activeEffects.contains(com.videomix.android.domain.EditorEffect.EMBOSS)
            val hasSketch = activeEffects.contains(com.videomix.android.domain.EditorEffect.SKETCH)
            val hasSepia = activeEffects.contains(com.videomix.android.domain.EditorEffect.SEPIA)
            val hasPosterize = activeEffects.contains(com.videomix.android.domain.EditorEffect.POSTERIZE)
            val hasSolarize = activeEffects.contains(com.videomix.android.domain.EditorEffect.SOLARIZE)
            val hasZoomBlur = activeEffects.contains(com.videomix.android.domain.EditorEffect.ZOOM_BLUR)

            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            glProgram.setFloatsUniform("uResolution", floatArrayOf(frameW, frameH))
            glProgram.setFloatUniform("uTime", sec)
            glProgram.setFloatUniform("uIntensity", intensity)
            glProgram.setFloatUniform("uScale", blockScale)
            glProgram.setFloatsUniform("uAccentColor", floatArrayOf(accR, accG, accB))
            glProgram.setFloatUniform("uBlurAmt", if (hasBlur) blurAmt else 0f)
            glProgram.setIntUniform("uPixelate", if (hasPixelate) 1 else 0)
            glProgram.setIntUniform("uRgbSplit", if (hasRgb || hasGlitch) 1 else 0)
            glProgram.setIntUniform("uGlitch", if (hasGlitch) 1 else 0)
            glProgram.setIntUniform("uVhs", if (hasVhs) 1 else 0)
            glProgram.setIntUniform("uRipple", if (hasRipple) 1 else 0)
            glProgram.setIntUniform("uWave", if (hasWave) 1 else 0)
            glProgram.setIntUniform("uFisheye", if (hasFisheye) 1 else 0)
            glProgram.setIntUniform("uMirrorWarp", if (hasMirrorWarp) 1 else 0)
            glProgram.setIntUniform("uSlice", if (hasSlice) 1 else 0)
            glProgram.setIntUniform("uMagnifier", if (hasMag) 1 else 0)
            glProgram.setIntUniform("uOutline", if (hasOutline) 1 else 0)
            glProgram.setIntUniform("uSharpen", if (hasSharpen) 1 else 0)
            glProgram.setIntUniform("uGrain", if (hasGrain) 1 else 0)
            glProgram.setIntUniform("uGlow", if (hasGlow) 1 else 0)
            glProgram.setFloatUniform("uVignetteAmt", if (hasVig) vigAmt else 0f)
            glProgram.setIntUniform("uShapeMask", if (hasShapeMask) 1 else 0)
            glProgram.setIntUniform("uLinearMask", if (hasLinearMask) 1 else 0)
            glProgram.setIntUniform("uLightFlash", if (hasLightFlash) 1 else 0)
            glProgram.setIntUniform("uHalftone", if (hasHalftone) 1 else 0)
            glProgram.setIntUniform("uCrosshatch", if (hasCrosshatch) 1 else 0)
            glProgram.setIntUniform("uSwirl", if (hasSwirl) 1 else 0)
            glProgram.setIntUniform("uKaleidoscope", if (hasKaleidoscope) 1 else 0)
            glProgram.setIntUniform("uEmboss", if (hasEmboss) 1 else 0)
            glProgram.setIntUniform("uSketch", if (hasSketch) 1 else 0)
            glProgram.setIntUniform("uSepia", if (hasSepia) 1 else 0)
            glProgram.setIntUniform("uPosterize", if (hasPosterize) 1 else 0)
            glProgram.setIntUniform("uSolarize", if (hasSolarize) 1 else 0)
            glProgram.setIntUniform("uZoomBlur", if (hasZoomBlur) 1 else 0)
            glProgram.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e, presentationTimeUs)
        }
    }

    override fun release() {
        super.release()
        try {
            glProgram.delete()
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e)
        }
    }

    companion object {
        private const val VERTEX_SHADER = """
            attribute vec4 aFramePosition;
            varying vec2 vTexSamplingCoord;
            void main() {
                gl_Position = aFramePosition;
                vTexSamplingCoord = vec2(aFramePosition.x * 0.5 + 0.5, aFramePosition.y * 0.5 + 0.5);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexSampler;
            uniform vec2 uResolution;
            uniform float uTime;
            uniform float uIntensity;
            uniform float uScale;
            uniform vec3 uAccentColor;
            uniform float uBlurAmt;
            uniform int uPixelate;
            uniform int uRgbSplit;
            uniform int uGlitch;
            uniform int uVhs;
            uniform int uRipple;
            uniform int uWave;
            uniform int uFisheye;
            uniform int uMirrorWarp;
            uniform int uSlice;
            uniform int uMagnifier;
            uniform int uOutline;
            uniform int uSharpen;
            uniform int uGrain;
            uniform int uGlow;
            uniform float uVignetteAmt;
            uniform int uShapeMask;
            uniform int uLinearMask;
            uniform int uLightFlash;
            uniform int uHalftone;
            uniform int uCrosshatch;
            uniform int uSwirl;
            uniform int uKaleidoscope;
            uniform int uEmboss;
            uniform int uSketch;
            uniform int uSepia;
            uniform int uPosterize;
            uniform int uSolarize;
            uniform int uZoomBlur;
            varying vec2 vTexSamplingCoord;

            float rand2(vec2 co) {
                return fract(sin(dot(co.xy, vec2(12.9898, 78.233))) * 43758.5453);
            }

            void main() {
                vec2 uv = vTexSamplingCoord;
                vec2 px = vec2(1.0) / max(uResolution, vec2(1.0));

                // UV distortion stages
                if (uKaleidoscope == 1) {
                    vec2 rel = uv - vec2(0.5);
                    float r = length(rel);
                    float segs = floor(mix(4.0, 12.0, uScale));
                    float tau = 6.28318530718;
                    float a = atan(rel.y, rel.x) + uTime * 0.25;
                    a = mod(a, tau / segs);
                    a = abs(a - tau / (segs * 2.0));
                    uv = clamp(r * vec2(cos(a), sin(a)) + vec2(0.5), 0.0, 1.0);
                }
                if (uSwirl == 1) {
                    vec2 rel = uv - vec2(0.5);
                    float dist = length(rel);
                    float radius = mix(0.28, 0.72, uScale);
                    if (dist < radius) {
                        float pct = (radius - dist) / radius;
                        float theta = pct * pct * (4.0 * uIntensity) * (1.0 + 0.15 * sin(uTime * 1.5));
                        float s = sin(theta);
                        float c = cos(theta);
                        rel = mat2(c, -s, s, c) * rel;
                        uv = clamp(rel + vec2(0.5), 0.0, 1.0);
                    }
                }
                if (uMirrorWarp == 1 && uv.x > 0.5) {
                    uv.x = 1.0 - uv.x;
                }
                if (uFisheye == 1) {
                    vec2 p = uv * 2.0 - 1.0;
                    float r = length(p);
                    float k = mix(0.0, 0.55, uIntensity * (0.4 + 0.6 * uScale));
                    float nr = r * (1.0 + k * r * r);
                    uv = clamp(p * (nr / max(r, 0.0001)) * 0.5 + 0.5, 0.0, 1.0);
                }
                if (uRipple == 1) {
                    vec2 d = uv - vec2(0.5);
                    float dist = length(d);
                    float freq = 18.0 + uScale * 28.0;
                    float wave = sin(dist * freq - uTime * 6.0) * (0.015 * uIntensity);
                    uv = clamp(uv + normalize(d + vec2(0.0001)) * wave, 0.0, 1.0);
                }
                if (uWave == 1) {
                    float amp = 0.022 * uIntensity;
                    float freq = 8.0 + uScale * 18.0;
                    uv.x = clamp(uv.x + sin(uv.y * freq + uTime * 4.5) * amp, 0.0, 1.0);
                }
                if (uSlice == 1) {
                    float slices = mix(6.0, 28.0, 1.0 - uScale);
                    float band = floor(uv.y * slices);
                    float shift = (mod(band, 2.0) == 0.0 ? 1.0 : -1.0) * 0.045 * uIntensity;
                    uv.x = fract(uv.x + shift);
                }
                if (uGlitch == 1) {
                    float band = floor(uv.y * 24.0 + uTime * 6.0);
                    float n = rand2(vec2(band, floor(uTime * 12.0)));
                    if (n > 0.72) {
                        uv.x = fract(uv.x + (n - 0.85) * 0.28 * uIntensity);
                    }
                }
                if (uMagnifier == 1) {
                    vec2 d = uv - vec2(0.5);
                    float r = length(d);
                    float lensR = 0.22 + uScale * 0.14;
                    if (r < lensR) {
                        float zoom = 1.0 + uIntensity * 0.9;
                        uv = clamp(vec2(0.5) + d / zoom, 0.0, 1.0);
                    }
                }
                if (uPixelate == 1) {
                    float blocks = mix(120.0, 18.0, clamp(uScale * 0.7 + uIntensity * 0.3, 0.0, 1.0));
                    vec2 cell = vec2(1.0 / blocks, (uResolution.x / max(uResolution.y, 1.0)) / blocks);
                    uv = clamp(floor(uv / cell) * cell + cell * 0.5, 0.0, 1.0);
                }

                // Base sampling (ZoomBlur / Blur / RGB Split / Sharpen / Standard)
                vec3 col;
                if (uZoomBlur == 1) {
                    vec2 dir = (uv - vec2(0.5)) * (0.014 * uIntensity * (0.5 + 0.8 * uScale));
                    vec3 acc = vec3(0.0);
                    acc += texture2D(uTexSampler, uv).rgb * 0.18;
                    acc += texture2D(uTexSampler, clamp(uv - dir * 1.0, 0.0, 1.0)).rgb * 0.16;
                    acc += texture2D(uTexSampler, clamp(uv - dir * 2.0, 0.0, 1.0)).rgb * 0.14;
                    acc += texture2D(uTexSampler, clamp(uv - dir * 3.0, 0.0, 1.0)).rgb * 0.12;
                    acc += texture2D(uTexSampler, clamp(uv - dir * 4.0, 0.0, 1.0)).rgb * 0.10;
                    acc += texture2D(uTexSampler, clamp(uv + dir * 1.0, 0.0, 1.0)).rgb * 0.12;
                    acc += texture2D(uTexSampler, clamp(uv + dir * 2.0, 0.0, 1.0)).rgb * 0.10;
                    acc += texture2D(uTexSampler, clamp(uv + dir * 3.0, 0.0, 1.0)).rgb * 0.08;
                    col = acc;
                } else if (uBlurAmt > 0.01) {
                    vec2 r = px * (uBlurAmt * 22.0);
                    vec3 sum = texture2D(uTexSampler, uv).rgb * 0.227;
                    sum += texture2D(uTexSampler, clamp(uv + vec2( r.x,  0.0), 0.0, 1.0)).rgb * 0.12;
                    sum += texture2D(uTexSampler, clamp(uv + vec2(-r.x,  0.0), 0.0, 1.0)).rgb * 0.12;
                    sum += texture2D(uTexSampler, clamp(uv + vec2( 0.0,  r.y), 0.0, 1.0)).rgb * 0.12;
                    sum += texture2D(uTexSampler, clamp(uv + vec2( 0.0, -r.y), 0.0, 1.0)).rgb * 0.12;
                    sum += texture2D(uTexSampler, clamp(uv + vec2( r.x * 1.4,  r.y * 1.4), 0.0, 1.0)).rgb * 0.073;
                    sum += texture2D(uTexSampler, clamp(uv + vec2(-r.x * 1.4,  r.y * 1.4), 0.0, 1.0)).rgb * 0.073;
                    sum += texture2D(uTexSampler, clamp(uv + vec2( r.x * 1.4, -r.y * 1.4), 0.0, 1.0)).rgb * 0.073;
                    sum += texture2D(uTexSampler, clamp(uv + vec2(-r.x * 1.4, -r.y * 1.4), 0.0, 1.0)).rgb * 0.073;
                    col = sum;
                } else if (uRgbSplit == 1) {
                    float off = (0.004 + 0.016 * uIntensity);
                    float cr = texture2D(uTexSampler, clamp(uv + vec2(off, 0.0), 0.0, 1.0)).r;
                    float cg = texture2D(uTexSampler, uv).g;
                    float cb = texture2D(uTexSampler, clamp(uv - vec2(off, 0.0), 0.0, 1.0)).b;
                    col = vec3(cr, cg, cb);
                } else if (uSharpen == 1) {
                    vec3 c = texture2D(uTexSampler, uv).rgb;
                    vec3 n = texture2D(uTexSampler, clamp(uv + vec2(0.0, px.y), 0.0, 1.0)).rgb;
                    vec3 s = texture2D(uTexSampler, clamp(uv - vec2(0.0, px.y), 0.0, 1.0)).rgb;
                    vec3 e = texture2D(uTexSampler, clamp(uv + vec2(px.x, 0.0), 0.0, 1.0)).rgb;
                    vec3 w = texture2D(uTexSampler, clamp(uv - vec2(px.x, 0.0), 0.0, 1.0)).rgb;
                    col = clamp(c * (1.0 + uIntensity * 1.4) - (n + s + e + w) * (uIntensity * 0.35), 0.0, 1.0);
                } else {
                    col = texture2D(uTexSampler, uv).rgb;
                }

                // Artistic open-source GLSL post-processing stages
                if (uSepia == 1) {
                    vec3 sep = vec3(
                        dot(col, vec3(0.393, 0.769, 0.189)),
                        dot(col, vec3(0.349, 0.686, 0.168)),
                        dot(col, vec3(0.272, 0.534, 0.131))
                    );
                    col = mix(col, sep, uIntensity);
                }
                if (uPosterize == 1) {
                    float levels = max(2.0, floor(mix(10.0, 3.0, uScale * 0.6 + uIntensity * 0.4)));
                    vec3 post = floor(col * levels) / levels;
                    col = mix(col, post, uIntensity);
                }
                if (uSolarize == 1) {
                    float thresh = mix(0.75, 0.28, uScale);
                    vec3 sol = vec3(
                        col.r > thresh ? 1.0 - col.r : col.r,
                        col.g > thresh ? 1.0 - col.g : col.g,
                        col.b > thresh ? 1.0 - col.b : col.b
                    );
                    col = mix(col, sol, uIntensity);
                }
                if (uEmboss == 1) {
                    vec2 stepPx = px * (1.0 + uScale * 2.2);
                    vec3 tl = texture2D(uTexSampler, clamp(uv - stepPx, 0.0, 1.0)).rgb;
                    vec3 br = texture2D(uTexSampler, clamp(uv + stepPx, 0.0, 1.0)).rgb;
                    vec3 diff = (br - tl) * 2.0 + vec3(0.5);
                    float g = dot(diff, vec3(0.299, 0.587, 0.114));
                    col = mix(col, vec3(g), uIntensity);
                }
                if (uSketch == 1) {
                    vec2 stepPx = px * (1.2 + uScale * 1.8);
                    float lL = dot(texture2D(uTexSampler, clamp(uv - vec2(stepPx.x, 0.0), 0.0, 1.0)).rgb, vec3(0.299, 0.587, 0.114));
                    float lR = dot(texture2D(uTexSampler, clamp(uv + vec2(stepPx.x, 0.0), 0.0, 1.0)).rgb, vec3(0.299, 0.587, 0.114));
                    float lU = dot(texture2D(uTexSampler, clamp(uv + vec2(0.0, stepPx.y), 0.0, 1.0)).rgb, vec3(0.299, 0.587, 0.114));
                    float lD = dot(texture2D(uTexSampler, clamp(uv - vec2(0.0, stepPx.y), 0.0, 1.0)).rgb, vec3(0.299, 0.587, 0.114));
                    float edge = clamp(length(vec2(lR - lL, lU - lD)) * 4.2, 0.0, 1.0);
                    vec3 paper = vec3(0.96, 0.95, 0.92);
                    vec3 ink = uAccentColor * 0.15;
                    col = mix(col, mix(paper, ink, edge), uIntensity);
                }
                if (uHalftone == 1) {
                    float density = mix(95.0, 32.0, uScale);
                    vec2 st = uv * vec2(density, density * (uResolution.y / max(uResolution.x, 1.0)));
                    vec2 nearest = fract(st) - vec2(0.5);
                    float lum = dot(col, vec3(0.299, 0.587, 0.114));
                    float radius = sqrt(max(0.0, 1.0 - lum)) * 0.58;
                    float dotMask = step(length(nearest), radius);
                    vec3 htCol = mix(vec3(0.98), col * 0.85 * uAccentColor + col * 0.15, dotMask);
                    col = mix(col, htCol, uIntensity);
                }
                if (uCrosshatch == 1) {
                    float lum = dot(col, vec3(0.299, 0.587, 0.114));
                    float spacing = mix(6.0, 16.0, uScale);
                    vec2 fc = vTexSamplingCoord * uResolution;
                    vec3 hatch = vec3(0.98);
                    if (lum < 0.78 && mod(fc.x + fc.y, spacing) < 1.6) hatch = vec3(0.12);
                    if (lum < 0.54 && mod(fc.x - fc.y, spacing) < 1.6) hatch = vec3(0.08);
                    if (lum < 0.32 && mod(fc.x + fc.y - spacing * 0.5, spacing) < 1.8) hatch = vec3(0.05);
                    if (lum < 0.16 && mod(fc.x - fc.y - spacing * 0.5, spacing) < 1.8) hatch = vec3(0.02);
                    col = mix(col, hatch, uIntensity);
                }

                // Sobel edge outline overlay
                if (uOutline == 1) {
                    vec2 stepPx = px * (1.2 + uScale * 2.4);
                    float lL = dot(texture2D(uTexSampler, clamp(uv - vec2(stepPx.x, 0.0), 0.0, 1.0)).rgb, vec3(0.299, 0.587, 0.114));
                    float lR = dot(texture2D(uTexSampler, clamp(uv + vec2(stepPx.x, 0.0), 0.0, 1.0)).rgb, vec3(0.299, 0.587, 0.114));
                    float lU = dot(texture2D(uTexSampler, clamp(uv + vec2(0.0, stepPx.y), 0.0, 1.0)).rgb, vec3(0.299, 0.587, 0.114));
                    float lD = dot(texture2D(uTexSampler, clamp(uv - vec2(0.0, stepPx.y), 0.0, 1.0)).rgb, vec3(0.299, 0.587, 0.114));
                    float edge = clamp(length(vec2(lR - lL, lU - lD)) * 3.8, 0.0, 1.0);
                    col = mix(col, uAccentColor, edge * uIntensity);
                }

                if (uVhs == 1) {
                    float scan = sin(vTexSamplingCoord.y * uResolution.y * 0.65) * 0.08 * uIntensity;
                    col = clamp(col - vec3(scan), 0.0, 1.0);
                }
                if (uGrain == 1) {
                    float g = (rand2(vTexSamplingCoord * uResolution + vec2(uTime * 100.0)) - 0.5) * 0.22 * uIntensity;
                    col = clamp(col + vec3(g), 0.0, 1.0);
                }
                if (uGlow == 1) {
                    float dGlow = length(vTexSamplingCoord - vec2(0.5));
                    col = clamp(col + uAccentColor * max(0.0, 1.0 - dGlow * 1.45) * 0.35 * uIntensity, 0.0, 1.0);
                }
                if (uLightFlash == 1) {
                    float pulse = (0.5 + 0.5 * sin(uTime * 12.0)) * 0.34 * uIntensity;
                    col = clamp(col + vec3(pulse), 0.0, 1.0);
                }
                if (uVignetteAmt > 0.01) {
                    float d = length(vTexSamplingCoord - vec2(0.5));
                    float vig = smoothstep(0.35, 0.85, d) * uVignetteAmt;
                    col *= (1.0 - vig);
                }
                if (uShapeMask == 1) {
                    float d = length(vTexSamplingCoord - vec2(0.5));
                    float mask = 1.0 - smoothstep(0.28, 0.48, d) * uIntensity;
                    col *= mask;
                }
                if (uLinearMask == 1) {
                    float edge = abs(vTexSamplingCoord.y - 0.5) * 2.0;
                    float mask = 1.0 - smoothstep(0.45, 0.92, edge) * uIntensity;
                    col *= mask;
                }

                gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
            }
        """
    }
}


