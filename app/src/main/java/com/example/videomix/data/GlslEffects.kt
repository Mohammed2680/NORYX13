package com.example.videomix.data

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
import com.example.videomix.domain.ChromaKeySettings
import com.example.videomix.domain.Keyframe
import com.example.videomix.domain.sampleKeyframes
import java.io.IOException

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
    private val backgroundColorHex: Long
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return ChromaKeyAndOpacityShaderProgram(
            context = context,
            useHdr = useHdr,
            chromaKey = chromaKey,
            keyframes = keyframes,
            backgroundColorHex = backgroundColorHex
        )
    }

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean {
        val hasOpacityKf = keyframes.any { it.opacity < 0.995f }
        return !chromaKey.enabled && !hasOpacityKf
    }
}

@UnstableApi
private class ChromaKeyAndOpacityShaderProgram(
    context: Context,
    useHdr: Boolean,
    private val chromaKey: ChromaKeySettings,
    private val keyframes: List<Keyframe>,
    backgroundColorHex: Long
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
            glProgram.setFloatUniform("uSimilarity", chromaKey.similarity.coerceIn(0.05f, 0.85f))
            glProgram.setFloatUniform("uSmoothness", chromaKey.smoothness.coerceIn(0.01f, 0.45f))
            glProgram.setFloatUniform("uSpill", chromaKey.spillSuppression.coerceIn(0f, 1f))
            glProgram.setFloatUniform("uOpacity", opacity)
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
            uniform float uOpacity;
            varying vec2 vTexSamplingCoord;

            vec2 rgbToCbCr(vec3 c) {
                float cb = -0.168736 * c.r - 0.331264 * c.g + 0.5 * c.b;
                float cr =  0.5 * c.r - 0.418688 * c.g - 0.081312 * c.b;
                return vec2(cb, cr);
            }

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
                    float keyMask = smoothstep(uSimilarity, uSimilarity + uSmoothness, dist);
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
                vec3 outRgb = mix(bg, fg, clamp(alpha, 0.0, 1.0));
                gl_FragColor = vec4(outRgb, 1.0);
            }
        """
    }
}
