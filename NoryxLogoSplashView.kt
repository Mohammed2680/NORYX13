package com.debts.android

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.Choreographer
import android.view.View
import android.view.animation.PathInterpolator
import androidx.core.graphics.PathParser
import kotlin.math.min

/**
 * الشعار الاول في التطبيق نفسه، وليس طبقة فوقه: يحل محل موضع WebView
 * عند بدء التشغيل (واحد منهما فقط مرئي)، وبعد اكتمال الحركة يتبادلان
 * الظهور في الموضع نفسه. لا شعار شبحي: الخلفية وحدها حتى يبدا حرف N،
 * وكل عنصر مخفي تماما قبل دوره.
 *
 * التوقيت والمنحنيات مطابقة لملف المرجع:
 * N: تاخير 450ms ومدة 950ms و cubic-bezier(.4,.05,.3,1) وقص من اليسار.
 * الاطار: تاخير 1450ms ومدة 1150ms خطي، مسحة دائرية مستمرة من 210deg.
 * المستطيلات: 2550/2750/2950ms ومدة 500ms و cubic-bezier(.2,.9,.3,1.2)،
 * من -56px وشفافية 0 الى +5px وشفافية كاملة عند 60% ثم 0.
 *
 * السلاسة: Choreographer بمزامنة VSync، تقدم زمني مستمر من
 * frameTimeNanos، تسريع عتادي، والخلفية وكل عنصر مرسومة مسبقا في
 * Bitmap عند تغير الحجم فقط، فلا تحليل مسارات ولا تخصيصات داخل onDraw.
 */
class NoryxLogoSplashView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs), Choreographer.FrameCallback {

    var onAnimationFinished: (() -> Unit)? = null

    private val mintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#78F9BA")
        style = Paint.Style.FILL
    }
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val frameData = listOf(
        "M298,307 L282,328 L279,335 L277,337 L277,339 L273,345 L264,372 L265,374 L264,375 L263,385 L266,386 L272,386 L273,385 L281,385 L282,386 L293,386 L294,385 L296,386 L297,385 L304,385 L305,386 L306,385 L321,385 L322,386 L324,385 L324,381 L326,377 L326,374 L330,367 L332,361 L341,348 L354,335 L373,322 L375,322 L382,318 L384,318 L390,315 L393,315 L402,312 L407,312 L408,311 L416,311 L417,310 L857,310 L858,311 L865,311 L871,313 L876,313 L888,317 L903,324 L915,332 L924,340 L938,358 L944,370 L947,379 L948,388 L949,389 L949,812 L948,813 L948,818 L947,819 L947,822 L944,831 L937,845 L932,851 L930,855 L911,873 L908,874 L898,881 L896,881 L889,885 L878,888 L875,890 L861,891 L860,892 L746,892 L745,891 L742,891 L741,892 L681,892 L680,891 L675,891 L674,892 L529,892 L528,891 L525,892 L473,892 L472,891 L467,891 L466,892 L415,892 L414,891 L403,891 L399,889 L395,889 L391,887 L388,887 L382,884 L379,884 L377,882 L363,875 L354,868 L342,856 L332,841 L326,825 L326,822 L324,817 L324,812 L323,811 L323,755 L322,754 L263,754 L262,755 L262,817 L263,818 L264,830 L265,831 L265,835 L267,839 L267,842 L271,854 L273,857 L273,859 L281,875 L295,895 L303,903 L303,904 L316,916 L328,925 L356,940 L371,945 L382,947 L383,948 L394,949 L395,950 L401,950 L402,951 L867,951 L868,950 L876,950 L877,949 L889,948 L893,946 L900,945 L904,943 L907,943 L910,941 L917,939 L928,933 L930,933 L953,918 L973,899 L982,888 L982,886 L988,879 L988,877 L992,872 L995,866 L995,864 L1002,849 L1002,846 L1004,842 L1005,832 L1006,831 L1006,825 L1007,824 L1007,804 L1008,803 L1007,802 L1007,799 L1008,798 L1008,785 L1007,784 L1008,783 L1008,778 L1007,777 L1008,774 L1008,762 L1007,761 L1007,758 L1008,757 L1007,755 L1007,752 L1008,751 L1008,748 L1007,747 L1007,742 L1008,741 L1008,730 L1007,729 L1007,726 L1008,725 L1008,601 L1007,600 L1008,597 L1008,569 L1007,568 L1008,565 L1007,562 L1008,560 L1007,558 L1008,556 L1008,552 L1007,551 L1008,550 L1008,538 L1007,537 L1007,533 L1008,532 L1007,530 L1008,529 L1008,506 L1007,505 L1007,498 L1008,497 L1008,441 L1007,440 L1007,436 L1008,435 L1007,433 L1008,430 L1008,394 L1007,393 L1007,382 L1006,381 L1006,375 L1005,374 L1004,364 L1003,363 L1003,360 L1001,354 L994,339 L994,337 L992,335 L986,323 L982,319 L980,315 L972,305 L964,297 L945,282 L921,269 L919,269 L916,267 L913,267 L907,264 L901,263 L899,261 L894,261 L885,258 L871,257 L870,256 L404,256 L403,257 L394,257 L393,258 L388,258 L387,259 L379,260 L366,265 L363,265 L355,269 L350,270 L338,276 L322,286 L308,297 L305,301 Z"
    )
    private val barData = listOf(
        "M198,429 L198,440 L200,443 L200,446 L204,453 L212,460 L222,464 L227,464 L228,465 L341,465 L342,464 L346,464 L352,462 L359,458 L367,449 L370,441 L370,426 L367,418 L357,407 L345,402 L225,402 L219,404 L210,409 L202,418 Z",
        "M199,565 L200,579 L203,586 L211,594 L217,598 L222,600 L226,600 L227,601 L342,601 L343,600 L351,599 L358,595 L366,587 L371,577 L371,562 L370,561 L369,554 L365,548 L360,543 L351,538 L345,537 L344,536 L228,536 L227,537 L221,538 L212,543 L203,553 Z",
        "M199,699 L199,711 L200,712 L200,717 L206,727 L212,732 L218,735 L224,736 L225,737 L238,737 L239,738 L240,737 L285,737 L286,738 L288,737 L317,737 L318,738 L319,737 L321,738 L322,737 L326,737 L327,738 L328,737 L329,738 L346,737 L358,732 L366,725 L369,720 L371,714 L371,711 L372,710 L372,700 L371,699 L370,692 L367,687 L358,678 L352,675 L345,674 L340,672 L339,673 L336,673 L335,672 L334,673 L331,673 L330,672 L312,672 L311,673 L310,672 L293,672 L292,673 L289,673 L288,672 L284,672 L283,673 L281,672 L278,672 L277,673 L267,673 L266,672 L233,672 L232,673 L227,673 L226,674 L219,675 L215,678 L213,678 L204,687 L201,692 L200,698 Z"
    )
    private val nData = listOf(
        "M417,452 L417,454 L414,457 L410,465 L408,475 L407,476 L407,481 L406,482 L406,578 L410,572 L409,571 L411,570 L411,568 L413,567 L419,557 L436,538 L452,526 L468,518 L477,515 L480,515 L481,514 L490,513 L491,512 L512,512 L513,513 L522,514 L523,515 L526,515 L532,517 L547,524 L561,533 L566,538 L570,540 L574,545 L575,545 L592,562 L592,563 L595,565 L595,566 L603,574 L606,579 L608,580 L611,585 L616,590 L632,611 L634,612 L636,616 L642,622 L650,634 L659,644 L661,648 L667,654 L668,657 L674,665 L683,675 L693,689 L704,701 L712,712 L714,713 L726,728 L732,734 L733,734 L737,739 L738,739 L751,751 L758,756 L761,757 L764,760 L779,767 L781,769 L787,771 L790,771 L800,775 L807,775 L808,776 L815,776 L816,777 L818,776 L821,777 L825,776 L827,777 L828,776 L834,776 L835,775 L843,774 L858,768 L861,765 L866,763 L867,761 L872,758 L884,743 L888,735 L891,726 L891,722 L892,721 L892,711 L893,710 L892,708 L892,698 L893,697 L893,692 L892,691 L892,677 L893,676 L892,675 L892,671 L893,670 L893,642 L892,641 L893,639 L888,643 L880,654 L867,666 L858,672 L844,678 L841,678 L840,679 L832,679 L831,680 L820,679 L811,676 L808,674 L806,674 L801,670 L798,669 L788,661 L774,647 L763,634 L736,598 L732,594 L722,579 L694,544 L688,535 L674,519 L672,515 L659,501 L656,496 L621,460 L608,449 L605,448 L600,443 L597,441 L595,441 L594,439 L568,425 L566,425 L563,423 L548,418 L545,418 L536,415 L531,415 L530,414 L512,413 L511,412 L501,412 L500,413 L488,413 L487,414 L476,415 L454,422 L446,426 L429,438 Z",
        "M892,413 L818,413 L817,414 L810,414 L809,415 L798,417 L787,422 L776,430 L771,435 L766,443 L763,446 L763,448 L760,453 L757,462 L756,474 L755,475 L755,569 L756,570 L756,581 L757,582 L757,585 L759,591 L763,599 L769,607 L779,617 L779,618 L795,630 L803,634 L815,638 L819,638 L820,639 L840,639 L841,638 L846,638 L847,637 L851,637 L857,635 L872,626 L884,613 L889,603 L891,597 L891,594 L892,593 L892,585 L893,584 L893,567 L892,566 L893,565 L892,563 L893,560 L893,515 L892,514 L892,507 L893,506 L892,504 L893,503 L893,490 L892,489 L893,488 L892,487 L892,478 L893,477 L892,476 L892,471 L893,470 L893,466 L892,465 L892,452 L893,451 L892,450 L892,443 L893,442 L892,427 L893,426 L893,418 L892,417 Z",
        "M262,481 L262,522 L321,522 L322,521 L322,482 L321,481 Z",
        "M412,607 L409,616 L408,626 L407,627 L407,818 L410,819 L466,819 L467,818 L472,818 L473,817 L476,817 L477,816 L480,816 L486,814 L497,808 L499,805 L501,805 L514,792 L524,775 L528,763 L528,760 L530,755 L530,748 L531,747 L531,641 L532,640 L536,643 L536,644 L548,657 L561,674 L567,680 L585,703 L590,708 L594,714 L600,720 L624,749 L632,757 L632,758 L643,769 L643,770 L661,788 L662,788 L677,802 L701,818 L705,819 L713,824 L715,824 L720,827 L726,829 L728,828 L730,830 L736,832 L746,833 L752,835 L780,836 L781,835 L797,834 L798,833 L802,833 L803,832 L806,832 L807,831 L810,831 L814,829 L820,828 L839,819 L841,817 L844,816 L846,813 L847,814 L854,809 L868,795 L867,794 L856,800 L847,803 L840,804 L839,805 L827,806 L826,807 L808,807 L807,806 L794,805 L793,804 L790,804 L789,803 L786,803 L785,802 L782,802 L773,799 L754,790 L740,781 L718,763 L703,747 L703,746 L700,744 L698,740 L696,739 L692,733 L682,722 L679,717 L674,712 L672,708 L664,699 L658,690 L653,685 L647,676 L642,671 L639,666 L636,664 L635,661 L624,647 L618,641 L609,628 L604,624 L604,622 L591,606 L586,602 L582,596 L580,595 L578,592 L557,572 L544,563 L530,556 L528,556 L525,554 L518,553 L517,552 L496,550 L495,551 L478,552 L460,558 L440,570 L432,578 L431,578 L418,595 Z M866,795 L867,794 L868,795 L867,796 Z",
        "M262,618 L262,658 L263,659 L314,659 L315,658 L316,659 L321,659 L322,657 L322,618 L309,618 L308,617 L295,617 L294,618 L293,617 L292,618 L279,618 L278,617 L272,618 L271,617 L265,617 Z"
    )

    // تحليل المسارات مرة واحدة عند الانشاء، لا اثناء الرسم
    private val framePaths = parse(frameData)
    private val barPaths = parse(barData)
    private val nPaths = parse(nData)

    private val nEase = PathInterpolator(0.4f, 0.05f, 0.3f, 1f)
    private val barEase = PathInterpolator(0.2f, 0.9f, 0.3f, 1.2f)
    private val barDelays = floatArrayOf(2550f, 2750f, 2950f)

    private var bgBitmap: Bitmap? = null
    private var nBitmap: Bitmap? = null
    private var frameBitmap: Bitmap? = null
    private val barBitmaps = arrayOfNulls<Bitmap>(3)
    private var stageLeft = 0f
    private var stageTop = 0f
    private var stageSize = 0f

    private val wedge = Path()
    private val wedgeBounds = RectF()

    private var startNanos = 0L
    private var running = false
    private var finished = false
    private var elapsedMs = 0f

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
        isClickable = true
        isFocusable = true
    }

    private fun parse(data: List<String>): List<Path> {
        val result = ArrayList<Path>(data.size)
        for (d in data) {
            result.add(PathParser.createPathFromPathData(d).apply {
                fillType = Path.FillType.EVEN_ODD
            })
        }
        return result
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return
        renderStaticBitmaps(w, h)
    }

    private fun renderStaticBitmaps(w: Int, h: Int) {
        bgBitmap?.recycle(); nBitmap?.recycle(); frameBitmap?.recycle()
        for (i in barBitmaps.indices) { barBitmaps[i]?.recycle(); barBitmaps[i] = null }

        val bg = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val bgCanvas = Canvas(bg)
        val vmax = maxOf(w, h).toFloat()
        bgPaint.shader = RadialGradient(
            w * 0.5f, h * 0.38f, vmax * 0.70f,
            intArrayOf(Color.parseColor("#0a2a6b"), Color.parseColor("#04163f"), Color.parseColor("#020d2b")),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
        )
        bgCanvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)
        // خط الضوء النعناعي المائل: linear-gradient(100deg, transparent 44%, rgba(120,249,186,.06) 50%, transparent 56%)
        bgPaint.shader = LinearGradient(
            0f, h.toFloat(), w.toFloat(), 0f,
            intArrayOf(Color.TRANSPARENT, Color.argb(15, 120, 249, 186), Color.TRANSPARENT),
            floatArrayOf(0.44f, 0.50f, 0.56f), Shader.TileMode.CLAMP
        )
        bgCanvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)
        bgPaint.shader = null
        bgBitmap = bg

        // الحجم والموضع مقاسان من لقطة شاشة البداية السابقة:
        // الشعار المرئي 19.8% من عرض الشاشة، مركزه افقيا 50.1%
        // وعموديا 45.8% من الارتفاع. رسمة الشعار المرئية تشغل
        // 81.9% من عرض مسرح 512 (بقية المسرح حشوة)، لذلك
        // حجم المسرح = 19.8 / 81.9 = 24.2% من اصغر بعد،
        // وزيد قليلا بطلب المستخدم الى 28.1% فيصير الشعار المرئي
        // نحو 23% من عرض الشاشة، اكبر قليلا من الايقونة السابقة.
        stageSize = min(w, h) * 0.281f
        stageLeft = w * 0.501f - stageSize * 0.499f
        stageTop = h * 0.458f - stageSize * 0.500f
        val size = stageSize.toInt().coerceAtLeast(1)
        nBitmap = renderElement(nPaths, size)
        frameBitmap = renderElement(framePaths, size)
        for (i in barPaths.indices) barBitmaps[i] = renderElement(listOf(barPaths[i]), size)
    }

    private fun renderElement(paths: List<Path>, size: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val scale = size / 512f
        canvas.scale(scale, scale)
        // تحويل مجموعة الشعار الرسمي نفسه: translate ثم scale
        canvas.translate(-56.540074f, -56.799014f)
        canvas.scale(0.517879162f, 0.517879162f)
        for (path in paths) canvas.drawPath(path, mintPaint)
        return bitmap
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!finished && !running) {
            running = true
            startNanos = 0L
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    override fun onDetachedFromWindow() {
        running = false
        Choreographer.getInstance().removeFrameCallback(this)
        super.onDetachedFromWindow()
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!running) return
        if (startNanos == 0L) startNanos = frameTimeNanos
        elapsedMs = (frameTimeNanos - startNanos) / 1_000_000f
        invalidate()
        if (elapsedMs >= TOTAL_MS) {
            running = false
            if (!finished) {
                finished = true
                onAnimationFinished?.invoke()
            }
        } else {
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    private fun phase(startMs: Float, durationMs: Float): Float =
        ((elapsedMs - startMs) / durationMs).coerceIn(0f, 1f)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val bg = bgBitmap ?: return
        canvas.drawBitmap(bg, 0f, 0f, bitmapPaint)
        if (stageSize <= 0f) return
        // 1) حرف N يمتلئ بمسحة من اليسار، ولا شيء قبله الا الخلفية
        val nBmp = nBitmap
        if (nBmp != null && elapsedMs >= 450f) {
            val p = nEase.getInterpolation(phase(450f, 950f))
            val clipRight = stageLeft + (-0.02f + 1.04f * p) * stageSize
            canvas.save()
            canvas.clipRect(stageLeft, stageTop, clipRight, stageTop + stageSize)
            canvas.drawBitmap(nBmp, stageLeft, stageTop, bitmapPaint)
            canvas.restore()
        }

        // 2) الاطار يمشي بمسحة دائرية مستمرة دون توقف من 210deg
        val frameBmp = frameBitmap
        if (frameBmp != null && elapsedMs >= 1450f) {
            val sweep = 360f * phase(1450f, 1150f)
            val cx = stageLeft + stageSize / 2f
            val cy = stageTop + stageSize / 2f
            val radius = stageSize
            wedge.reset()
            wedge.moveTo(cx, cy)
            wedgeBounds.set(cx - radius, cy - radius, cx + radius, cy + radius)
            // 210deg في CSS تعادل 120deg في Canvas، والدوران مع عقارب الساعة
            wedge.arcTo(wedgeBounds, 120f, sweep, false)
            wedge.close()
            canvas.save()
            canvas.clipPath(wedge)
            canvas.drawBitmap(frameBmp, stageLeft, stageTop, bitmapPaint)
            canvas.restore()
        }

        // 3) المستطيلات الثلاثة تدخل من اليسار بالتتابع
        for (i in barBitmaps.indices) {
            val bmp = barBitmaps[i] ?: continue
            val start = barDelays[i]
            if (elapsedMs < start) continue
            val raw = phase(start, 500f)
            val txCss: Float
            val alpha: Int
            if (raw < 0.6f) {
                val e = barEase.getInterpolation(raw / 0.6f)
                txCss = -56f + 61f * e
                alpha = (255f * e).toInt().coerceIn(0, 255)
            } else {
                val e = barEase.getInterpolation((raw - 0.6f) / 0.4f)
                txCss = 5f - 5f * e
                alpha = 255
            }
            bitmapPaint.alpha = alpha
            canvas.drawBitmap(bmp, stageLeft + txCss * stageSize / 223f, stageTop, bitmapPaint)
            bitmapPaint.alpha = 255
        }
    }

    companion object {
        private const val TOTAL_MS = 3450f
    }
}
