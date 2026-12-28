package com.example.moneymate.ui.splitbill

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.example.moneymate.R
import com.example.moneymate.model.BillPerson
import kotlin.math.ceil

/** Gambar orang di dalam tagihan, dengan bentuk yang sama seperti logo. */
class MatesView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    /** Huruf pertama namanya dan urutannya di tagihan, yang menentukan warnanya. */
    private data class Mate(val initial: String, val index: Int)

    private var mates: List<Mate> = emptyList()

    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = ResourcesCompat.getFont(context, R.font.jakarta_bold)
    }
    private val body = Path()

    init {
        // Nama dan bagiannya sudah tertulis di dekatnya.
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    /** Isi [only] untuk menggambar satu orang dengan warna yang sama seperti di gambar bersama. */
    fun show(people: List<BillPerson>, only: BillPerson? = null) {
        mates = people
            .mapIndexed { index, person -> Mate(person.name.take(1).uppercase(), index) }
            .filter { only == null || people[it.index].id == only.id }
            .take(MAX_MATES)
        requestLayout()
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val height = MeasureSpec.getSize(heightMeasureSpec)
        val mateWidth = height * WIDTH_RATIO
        val wanted = mateWidth * mates.size + mateWidth * GAP_RATIO * (mates.size - 1)
        setMeasuredDimension(
            resolveSize(ceil(wanted).toInt().coerceAtLeast(0), widthMeasureSpec), height
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val mateWidth = height * WIDTH_RATIO
        mates.forEachIndexed { position, mate ->
            drawMate(canvas, mate, left = position * mateWidth * (1 + GAP_RATIO), mateWidth)
        }
    }

    private fun drawMate(canvas: Canvas, mate: Mate, left: Float, mateWidth: Float) {
        val (bodyColor, textColor) = colors[mate.index % colors.size]
        bodyPaint.color = ContextCompat.getColor(context, bodyColor)
        textPaint.color = ContextCompat.getColor(context, textColor)

        val center = left + mateWidth / 2
        val headRadius = height * 0.17f
        canvas.drawCircle(center, headRadius, headRadius, bodyPaint)

        val bodyTop = height * 0.4f
        val radius = mateWidth / 2
        body.rewind()
        body.addRoundRect(
            left, bodyTop, left + mateWidth, height.toFloat(),
            floatArrayOf(radius, radius, radius, radius, 0f, 0f, 0f, 0f), Path.Direction.CW
        )
        canvas.drawPath(body, bodyPaint)

        textPaint.textSize = height * 0.32f
        val middle = (bodyTop + height) / 2 + height * 0.02f
        val baseline = middle - (textPaint.ascent() + textPaint.descent()) / 2
        canvas.drawText(mate.initial, center, baseline, textPaint)
    }

    private companion object {
        const val MAX_MATES = 5
        const val WIDTH_RATIO = 0.62f
        const val GAP_RATIO = 0.12f

        /** Warna badan dan hurufnya. Emas tidak dipakai karena latar tagihannya emas. */
        val colors = listOf(
            R.color.blue_accent to R.color.surface_white,
            R.color.chart_expense to R.color.text_primary,
            R.color.text_primary to R.color.surface_white,
            R.color.mate_mint to R.color.text_primary,
            R.color.mate_lilac to R.color.text_primary
        )
    }
}
