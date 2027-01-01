package com.example.moneymate.ui.savings

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.withClip
import com.example.moneymate.R

/** Lengkungan yang terisi dari bawah sesuai persen tabungan, dan menjadi emas saat tercapai. */
class GoalArchView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var percent = 0
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = ResourcesCompat.getFont(context, R.font.jakarta_extrabold)
    }
    private val arch = Path()

    fun show(percent: Int) {
        this.percent = percent
        contentDescription = context.getString(R.string.percent, percent)
        invalidate()
    }

    override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
        super.onSizeChanged(width, height, oldWidth, oldHeight)
        // Ukuran hurufnya mengikuti lebar lengkungan, agar 100% selalu muat.
        paint.textSize = width * 0.24f
        val top = width / 2f
        val bottom = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, 14f, resources.displayMetrics
        )
        arch.rewind()
        arch.addRoundRect(
            0f, 0f, width.toFloat(), height.toFloat(),
            floatArrayOf(top, top, top, top, bottom, bottom, bottom, bottom),
            Path.Direction.CW
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val fillTop = height * (1 - percent / 100f)
        val isReached = percent >= 100
        // Angkanya digambar dua kali, agar tetap terbaca di bagian yang terisi dan yang kosong.
        canvas.withClip(arch) {
            drawColor(color(R.color.blue_soft))
            drawPercent(canvas, R.color.text_primary)
            clipRect(0f, fillTop, width.toFloat(), height.toFloat())
            drawColor(color(if (isReached) R.color.gold else R.color.blue_accent))
            drawPercent(canvas, if (isReached) R.color.text_primary else R.color.surface_white)
        }
    }

    private fun drawPercent(canvas: Canvas, @ColorRes textColor: Int) {
        paint.color = color(textColor)
        val baseline = height * 0.58f - (paint.ascent() + paint.descent()) / 2
        canvas.drawText(context.getString(R.string.percent, percent), width / 2f, baseline, paint)
    }

    private fun color(@ColorRes color: Int): Int = ContextCompat.getColor(context, color)
}
