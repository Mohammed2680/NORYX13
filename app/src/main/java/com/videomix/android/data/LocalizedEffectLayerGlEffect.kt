package com.videomix.android.data

import android.content.Context
import android.graphics.Color
import android.opengl.GLES20
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import com.videomix.android.domain.EditorLayer
import com.videomix.android.domain.EffectLayerSpecs
import com.videomix.android.domain.sampleLayerAnimation
import java.io.IOException
import kotlin.math.cos
import kotlin.math.sin

/**
 * OpenGL ES 2.0 shader effect node for an independent timeline FX Layer (`LayerType.EFFECT`).
 *
 * Applies the selected effect strictly inside the layer's transformed bounding box
 * (position, width/height, scale, rotation, shape mask, feather, opacity, keyframes,
 * and In/Out/Expression animations) during its exact `[startMs..endMs]` window.
 */
@UnstableApi
class LocalizedEffectLayerGlEffect(
    private val layer: EditorLayer,
    private val clipOffsetMs: Long
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return LocalizedEffectLayerShaderProgram(context, useHdr, layer, clipOffsetMs)
    }

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean {
        return !layer.visible || layer.endMs <= layer.startMs || layer.style.visualEffect == null
    }
}

@UnstableApi
private class LocalizedEffectLayerShaderProgram(
    context: Context,
    useHdr: Boolean,
    private val layer: EditorLayer,
    private val clipOffsetMs: Long
) : BaseGlShaderProgram(useHdr, /* inputTexturePoolCapacity= */ 1) {

    private val glProgram: GlProgram
    private var frameW = 1280f
    private var frameH = 720f

    private val effectId = EffectLayerSpecs.shaderEffectId(layer.style.visualEffect)
    private val shapeId = EffectLayerSpecs.maskShapeId(layer.effectShape)
    private val intensity = EffectLayerSpecs.resolveParam(layer, EffectLayerSpecs.PARAM_INTENSITY, layer.style.effectIntensity).coerceIn(0.05f, 1f)
    private val paramScale = EffectLayerSpecs.resolveParam(layer, EffectLayerSpecs.PARAM_SCALE, layer.style.effectScale).coerceIn(0.1f, 1f)
    private val paramSpeed = EffectLayerSpecs.resolveParam(layer, EffectLayerSpecs.PARAM_SPEED, layer.style.effectSpeed).coerceIn(0.2f, 3.0f)
    private val blockSize = EffectLayerSpecs.resolveParam(layer, EffectLayerSpecs.PARAM_BLOCK_SIZE, 10f).coerceIn(5f, 20f)
    private val blurRadius = EffectLayerSpecs.resolveParam(layer, EffectLayerSpecs.PARAM_BLUR_RADIUS, 14f).coerceIn(2f, 30f)
    private val threshold = EffectLayerSpecs.resolveParam(layer, EffectLayerSpecs.PARAM_THRESHOLD, 0.5f).coerceIn(0.1f, 0.9f)
    private val levels = EffectLayerSpecs.resolveParam(layer, EffectLayerSpecs.PARAM_LEVELS, 4f).coerceIn(2f, 12f)
    private val feather = layer.crop.feather.coerceIn(0f, 0.5f)
    private val accR = Color.red(layer.style.effectColorHex.toInt()) / 255f
    private val accG = Color.green(layer.style.effectColorHex.toInt()) / 255f
    private val accB = Color.blue(layer.style.effectColorHex.toInt()) / 255f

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
        frameW = inputWidth.coerceAtLeast(2).toFloat()
        frameH = inputHeight.coerceAtLeast(2).toFloat()
        return Size(inputWidth, inputHeight)
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        try {
            val timelineMs = clipOffsetMs + (presentationTimeUs / 1000L).coerceAtLeast(0L)
            val active = layer.visible && timelineMs in layer.startMs..layer.endMs
            val sample = if (active) sampleLayerAnimation(layer, timelineMs) else null
            val effectiveAlpha = if (active && sample != null) sample.alpha.coerceIn(0f, 1f) else 0f

            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            glProgram.setIntUniform("uActive", if (effectiveAlpha > 0.005f) 1 else 0)
            glProgram.setIntUniform("uEffectId", effectId)
            glProgram.setIntUniform("uShapeId", shapeId)
            glProgram.setFloatsUniform("uResolution", floatArrayOf(frameW, frameH))
            glProgram.setFloatUniform("uTime", (timelineMs / 1000f) * paramSpeed)
            glProgram.setFloatUniform("uAlpha", effectiveAlpha)
            glProgram.setFloatUniform("uIntensity", intensity)
            glProgram.setFloatUniform("uScale", paramScale)
            glProgram.setFloatUniform("uBlockPx", EffectLayerSpecs.mosaicCellPx(blockSize, frameW))
            glProgram.setFloatUniform("uBlurPx", (blurRadius / 30f).coerceIn(0.05f, 1f) * 26f)
            glProgram.setFloatUniform("uThreshold", threshold)
            glProgram.setFloatUniform("uLevels", levels)
            glProgram.setFloatUniform("uFeather", feather)
            glProgram.setFloatsUniform("uAccentColor", floatArrayOf(accR, accG, accB))

            if (active && sample != null) {
                val box = EffectLayerSpecs.computeBox(layer, sample, frameW, frameH)
                // Flip Y from Compose top-origin to OpenGL bottom-origin coordinates
                val glCenterX = box.centerX
                val glCenterY = frameH - box.centerY
                val halfW = (box.width * 0.5f).coerceAtLeast(4f)
                val halfH = (box.height * 0.5f).coerceAtLeast(4f)
                val rad = Math.toRadians(box.rotationDeg.toDouble())
                glProgram.setFloatsUniform("uBoxCenterPx", floatArrayOf(glCenterX, glCenterY))
                glProgram.setFloatsUniform("uBoxHalfPx", floatArrayOf(halfW, halfH))
                glProgram.setFloatsUniform("uRotCosSin", floatArrayOf(cos(rad).toFloat(), sin(rad).toFloat()))
            } else {
                glProgram.setFloatsUniform("uBoxCenterPx", floatArrayOf(frameW * 0.5f, frameH * 0.5f))
                glProgram.setFloatsUniform("uBoxHalfPx", floatArrayOf(10f, 10f))
                glProgram.setFloatsUniform("uRotCosSin", floatArrayOf(1f, 0f))
            }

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
            uniform int uActive;
            uniform int uEffectId;
            uniform int uShapeId;
            uniform vec2 uResolution;
            uniform float uTime;
            uniform float uAlpha;
            uniform float uIntensity;
            uniform float uScale;
            uniform float uBlockPx;
            uniform float uBlurPx;
            uniform float uThreshold;
            uniform float uLevels;
            uniform float uFeather;
            uniform vec3 uAccentColor;
            uniform vec2 uBoxCenterPx;
            uniform vec2 uBoxHalfPx;
            uniform vec2 uRotCosSin;
            varying vec2 vTexSamplingCoord;

            float rand2(vec2 co) {
                return fract(sin(dot(co.xy, vec2(12.9898, 78.233))) * 43758.5453);
            }

            // Returns signed-distance-like mask value: <= 0 inside shape, > 0 outside
            float evalShapeDist(vec2 p) {
                // p is normalized box space in [-1..1]
                if (uShapeId == 0) {
                    vec2 d = abs(p) - vec2(1.0);
                    return max(d.x, d.y);
                } else if (uShapeId == 1) {
                    vec2 q = abs(p) - vec2(0.76);
                    return length(max(q, vec2(0.0))) + min(max(q.x, q.y), 0.0) - 0.24;
                } else if (uShapeId == 2 || uShapeId == 3) {
                    return length(p) - 1.0;
                } else if (uShapeId == 4) {
                    // Heart oriented upright in GL (flip y so lobe is on top)
                    vec2 h = vec2(p.x * 1.15, p.y * 1.15 + 0.15);
                    float a = h.x * h.x + h.y * h.y - 0.65;
                    return a * a * a - h.x * h.x * h.y * h.y * h.y;
                } else if (uShapeId == 5) {
                    float ang = atan(p.y, p.x);
                    float r = length(p);
                    float lobe = 0.68 + 0.32 * cos(ang * 5.0 - 1.5707963);
                    return r - lobe;
                } else if (uShapeId == 6) {
                    return abs(p.x) + abs(p.y) - 1.0;
                } else {
                    // Triangle pointing up
                    float y = 0.5 - p.y * 0.5; // 0 top .. 1 bottom
                    return max(abs(p.x) - y, max(y - 1.0, -y));
                }
            }

            void main() {
                vec2 uv = vTexSamplingCoord;
                vec4 baseSample = texture2D(uTexSampler, uv);
                if (uActive == 0 || uAlpha <= 0.005) {
                    gl_FragColor = baseSample;
                    return;
                }

                // Inverse-transform fragment position into layer's local box space [-1..1]
                vec2 fragPx = uv * uResolution;
                vec2 delta = fragPx - uBoxCenterPx;
                vec2 localPx = vec2(
                    delta.x * uRotCosSin.x + delta.y * uRotCosSin.y,
                    -delta.x * uRotCosSin.y + delta.y * uRotCosSin.x
                );
                vec2 boxUV = localPx / max(uBoxHalfPx, vec2(1.0));
                float sd = evalShapeDist(boxUV);
                float edge = max(0.015, uFeather * 0.55);
                float mask = 1.0 - smoothstep(-edge, edge, sd);
                if (mask <= 0.001) {
                    gl_FragColor = baseSample;
                    return;
                }

                vec2 px = vec2(1.0) / max(uResolution, vec2(1.0));
                vec2 sampleUv = uv;
                vec3 fxCol = baseSample.rgb;

                if (uEffectId == 2) {
                    // Real Mosaic / Pixelate with blockSize mapped to pixel cell width
                    vec2 cell = vec2(max(uBlockPx, 3.0)) / max(uResolution, vec2(1.0));
                    sampleUv = clamp((floor(uv / cell) + vec2(0.5)) * cell, 0.0, 1.0);
                    fxCol = texture2D(uTexSampler, sampleUv).rgb;
                } else if (uEffectId == 1) {
                    // Real Gaussian Blur (9-tap weighted kernel)
                    vec2 r = px * max(uBlurPx, 2.0);
                    vec3 sum = texture2D(uTexSampler, uv).rgb * 0.227;
                    sum += texture2D(uTexSampler, clamp(uv + vec2( r.x,  0.0), 0.0, 1.0)).rgb * 0.12;
                    sum += texture2D(uTexSampler, clamp(uv + vec2(-r.x,  0.0), 0.0, 1.0)).rgb * 0.12;
                    sum += texture2D(uTexSampler, clamp(uv + vec2( 0.0,  r.y), 0.0, 1.0)).rgb * 0.12;
                    sum += texture2D(uTexSampler, clamp(uv + vec2( 0.0, -r.y), 0.0, 1.0)).rgb * 0.12;
                    sum += texture2D(uTexSampler, clamp(uv + vec2( r.x * 1.4,  r.y * 1.4), 0.0, 1.0)).rgb * 0.073;
                    sum += texture2D(uTexSampler, clamp(uv + vec2(-r.x * 1.4,  r.y * 1.4), 0.0, 1.0)).rgb * 0.073;
                    sum += texture2D(uTexSampler, clamp(uv + vec2( r.x * 1.4, -r.y * 1.4), 0.0, 1.0)).rgb * 0.073;
                    sum += texture2D(uTexSampler, clamp(uv + vec2(-r.x * 1.4, -r.y * 1.4), 0.0, 1.0)).rgb * 0.073;
                    fxCol = sum;
                } else if (uEffectId == 3) {
                    fxCol = mix(baseSample.rgb, vec3(1.0) - baseSample.rgb, uIntensity);
                } else if (uEffectId == 4) {
                    vec3 sep = vec3(
                        dot(baseSample.rgb, vec3(0.393, 0.769, 0.189)),
                        dot(baseSample.rgb, vec3(0.349, 0.686, 0.168)),
                        dot(baseSample.rgb, vec3(0.272, 0.534, 0.131))
                    );
                    fxCol = mix(baseSample.rgb, clamp(sep, 0.0, 1.0), uIntensity);
                } else if (uEffectId == 5) {
                    float lv = max(uLevels, 2.0);
                    vec3 post = floor(baseSample.rgb * lv + vec3(0.5)) / lv;
                    fxCol = mix(baseSample.rgb, post, uIntensity);
                } else if (uEffectId == 6) {
                    float luma = dot(baseSample.rgb, vec3(0.299, 0.587, 0.114));
                    vec3 sol = luma > uThreshold ? (vec3(1.0) - baseSample.rgb) : baseSample.rgb;
                    fxCol = mix(baseSample.rgb, sol, uIntensity);
                } else if (uEffectId == 7) {
                    float dist = length(boxUV);
                    float radius = 1.0;
                    if (dist < radius) {
                        float pct = (radius - dist) / radius;
                        float theta = pct * pct * (3.5 * uIntensity);
                        float s = sin(theta);
                        float c = cos(theta);
                        vec2 ruv = vec2(boxUV.x * c - boxUV.y * s, boxUV.x * s + boxUV.y * c);
                        vec2 world = (uBoxCenterPx + vec2(ruv.x * uBoxHalfPx.x, ruv.y * uBoxHalfPx.y)) / uResolution;
                        fxCol = texture2D(uTexSampler, clamp(world, 0.0, 1.0)).rgb;
                    }
                } else if (uEffectId == 8) {
                    float r = length(boxUV);
                    float segs = floor(mix(4.0, 10.0, uScale));
                    float tau = 6.28318530718;
                    float a = mod(atan(boxUV.y, boxUV.x) + uTime * 0.25, tau / segs);
                    a = abs(a - tau / (segs * 2.0));
                    vec2 k = r * vec2(cos(a), sin(a));
                    vec2 world = (uBoxCenterPx + k * uBoxHalfPx) / uResolution;
                    fxCol = texture2D(uTexSampler, clamp(world, 0.0, 1.0)).rgb;
                } else if (uEffectId == 9) {
                    float freq = mix(40.0, 110.0, 1.0 - uScale);
                    vec2 nearest = 2.0 * fract(uv * freq) - 1.0;
                    float luma = dot(baseSample.rgb, vec3(0.299, 0.587, 0.114));
                    float dotMask = step(length(nearest), sqrt(1.0 - luma) * 1.15);
                    fxCol = mix(baseSample.rgb, mix(vec3(0.95), uAccentColor * 0.25, dotMask), uIntensity);
                } else if (uEffectId == 10) {
                    float luma = dot(baseSample.rgb, vec3(0.299, 0.587, 0.114));
                    float stepPx = mix(6.0, 18.0, uScale);
                    float hatch = 1.0;
                    if (luma < 0.75 && mod(fragPx.x + fragPx.y, stepPx) < 1.5) hatch = 0.2;
                    if (luma < 0.45 && mod(fragPx.x - fragPx.y + 4096.0, stepPx) < 1.5) hatch = 0.12;
                    fxCol = mix(baseSample.rgb, vec3(hatch), uIntensity);
                } else if (uEffectId == 11) {
                    vec3 tl = texture2D(uTexSampler, clamp(uv - px, 0.0, 1.0)).rgb;
                    vec3 br = texture2D(uTexSampler, clamp(uv + px, 0.0, 1.0)).rgb;
                    vec3 diff = (br - tl) * (1.2 + uIntensity * 2.0) + vec3(0.5);
                    fxCol = mix(baseSample.rgb, clamp(vec3(dot(diff, vec3(0.299, 0.587, 0.114))), 0.0, 1.0), uIntensity);
                } else if (uEffectId == 12) {
                    vec3 n = texture2D(uTexSampler, clamp(uv + vec2(0.0, px.y), 0.0, 1.0)).rgb;
                    vec3 e = texture2D(uTexSampler, clamp(uv + vec2(px.x, 0.0), 0.0, 1.0)).rgb;
                    float edgeV = length(baseSample.rgb - n) + length(baseSample.rgb - e);
                    fxCol = mix(baseSample.rgb, vec3(clamp(1.0 - edgeV * (2.5 + uIntensity * 4.0), 0.0, 1.0)), uIntensity);
                } else if (uEffectId == 13) {
                    vec2 dir = (uv - (uBoxCenterPx / uResolution)) * (0.018 * uIntensity * (0.5 + uScale));
                    vec3 acc = baseSample.rgb * 0.25;
                    acc += texture2D(uTexSampler, clamp(uv - dir, 0.0, 1.0)).rgb * 0.2;
                    acc += texture2D(uTexSampler, clamp(uv - dir * 2.0, 0.0, 1.0)).rgb * 0.15;
                    acc += texture2D(uTexSampler, clamp(uv + dir, 0.0, 1.0)).rgb * 0.2;
                    acc += texture2D(uTexSampler, clamp(uv + dir * 2.0, 0.0, 1.0)).rgb * 0.2;
                    fxCol = acc;
                } else if (uEffectId == 14 || uEffectId == 15) {
                    float band = floor(uv.y * 20.0 + uTime * 5.0);
                    float jit = uEffectId == 15 && rand2(vec2(band, floor(uTime * 10.0))) > 0.72
                        ? (rand2(vec2(band, 3.1)) - 0.5) * 0.12 * uIntensity : 0.0;
                    float off = 0.005 + 0.014 * uIntensity;
                    float cr = texture2D(uTexSampler, clamp(vec2(uv.x + jit + off, uv.y), 0.0, 1.0)).r;
                    float cg = texture2D(uTexSampler, clamp(vec2(uv.x + jit, uv.y), 0.0, 1.0)).g;
                    float cb = texture2D(uTexSampler, clamp(vec2(uv.x + jit - off, uv.y), 0.0, 1.0)).b;
                    fxCol = vec3(cr, cg, cb);
                } else if (uEffectId == 16) {
                    float scan = sin(fragPx.y * 1.4) * 0.12 * uIntensity;
                    fxCol = clamp(baseSample.rgb - vec3(scan), 0.0, 1.0);
                } else if (uEffectId == 17) {
                    float d = length(boxUV);
                    float w = sin(d * (14.0 + uScale * 20.0) - uTime * 5.0) * 0.018 * uIntensity;
                    fxCol = texture2D(uTexSampler, clamp(uv + normalize(boxUV + vec2(0.001)) * w, 0.0, 1.0)).rgb;
                } else if (uEffectId == 18) {
                    float sx = sin(uv.y * (10.0 + uScale * 16.0) + uTime * 4.0) * 0.02 * uIntensity;
                    fxCol = texture2D(uTexSampler, clamp(vec2(uv.x + sx, uv.y), 0.0, 1.0)).rgb;
                } else if (uEffectId == 19) {
                    float r = length(boxUV);
                    float k = 0.55 * uIntensity;
                    vec2 warped = boxUV * (1.0 + k * r * r);
                    vec2 world = (uBoxCenterPx + warped * uBoxHalfPx) / uResolution;
                    fxCol = texture2D(uTexSampler, clamp(world, 0.0, 1.0)).rgb;
                } else if (uEffectId == 20) {
                    vec2 mx = vec2(abs(boxUV.x), boxUV.y);
                    vec2 world = (uBoxCenterPx + mx * uBoxHalfPx) / uResolution;
                    fxCol = texture2D(uTexSampler, clamp(world, 0.0, 1.0)).rgb;
                } else if (uEffectId == 21) {
                    float slices = mix(6.0, 22.0, 1.0 - uScale);
                    float sId = floor((boxUV.y * 0.5 + 0.5) * slices);
                    float sh = (mod(sId, 2.0) == 0.0 ? 1.0 : -1.0) * 0.04 * uIntensity;
                    fxCol = texture2D(uTexSampler, clamp(vec2(uv.x + sh, uv.y), 0.0, 1.0)).rgb;
                } else if (uEffectId == 22) {
                    float zoom = 1.0 + uIntensity * 0.9;
                    vec2 world = (uBoxCenterPx + (localPx / zoom)) / uResolution;
                    fxCol = texture2D(uTexSampler, clamp(world, 0.0, 1.0)).rgb;
                } else if (uEffectId == 23) {
                    float borderMask = smoothstep(0.86, 0.96, max(abs(boxUV.x), abs(boxUV.y)));
                    fxCol = mix(baseSample.rgb, uAccentColor, borderMask * uIntensity);
                } else if (uEffectId == 24) {
                    vec3 avg = (
                        texture2D(uTexSampler, clamp(uv + vec2(px.x, 0.0), 0.0, 1.0)).rgb +
                        texture2D(uTexSampler, clamp(uv - vec2(px.x, 0.0), 0.0, 1.0)).rgb +
                        texture2D(uTexSampler, clamp(uv + vec2(0.0, px.y), 0.0, 1.0)).rgb +
                        texture2D(uTexSampler, clamp(uv - vec2(0.0, px.y), 0.0, 1.0)).rgb
                    ) * 0.25;
                    fxCol = clamp(baseSample.rgb + (baseSample.rgb - avg) * (uIntensity * 2.2), 0.0, 1.0);
                } else if (uEffectId == 25) {
                    float n = (rand2(fragPx + vec2(uTime * 100.0)) - 0.5) * 0.25 * uIntensity;
                    fxCol = clamp(baseSample.rgb + vec3(n), 0.0, 1.0);
                } else if (uEffectId == 26) {
                    float glow = max(0.0, 1.0 - length(boxUV)) * uIntensity * 0.55;
                    fxCol = clamp(baseSample.rgb + uAccentColor * glow, 0.0, 1.0);
                } else if (uEffectId == 27) {
                    float v = smoothstep(0.45, 1.0, length(boxUV)) * uIntensity * 0.85;
                    fxCol = mix(baseSample.rgb, vec3(0.0), v);
                } else if (uEffectId == 28) {
                    fxCol = mix(baseSample.rgb, vec3(1.0), uIntensity * 0.45);
                } else if (uEffectId == 29) {
                    float g = dot(baseSample.rgb, vec3(0.299, 0.587, 0.114));
                    fxCol = mix(baseSample.rgb, vec3(g), uIntensity);
                } else if (uEffectId == 30) {
                    vec3 tint = mix(vec3(0.0, 0.9, 1.0), vec3(1.0, 0.25, 0.5), clamp(boxUV.x * 0.5 + 0.5, 0.0, 1.0));
                    fxCol = mix(baseSample.rgb, tint, uIntensity * 0.35);
                } else if (uEffectId == 31) {
                    fxCol = clamp(pow(max(baseSample.rgb, vec3(0.0)), vec3(0.85)) * (1.0 + 0.18 * uIntensity), 0.0, 1.0);
                } else if (uEffectId == 32) {
                    float m = smoothstep(0.55, 1.0, length(boxUV));
                    fxCol = mix(baseSample.rgb, vec3(0.0), m * uIntensity * 0.9);
                } else if (uEffectId == 33) {
                    float m = smoothstep(0.45, 1.0, abs(boxUV.y));
                    fxCol = mix(baseSample.rgb, vec3(0.0), m * uIntensity * 0.85);
                }

                float finalMix = clamp(mask * uAlpha, 0.0, 1.0);
                gl_FragColor = vec4(mix(baseSample.rgb, fxCol, finalMix), baseSample.a);
            }
        """
    }
}
