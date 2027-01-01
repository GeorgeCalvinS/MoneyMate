package com.example.moneymate.ui.report

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.example.moneymate.R
import com.example.moneymate.model.Currency
import com.example.moneymate.model.HomeCurrency
import com.example.moneymate.model.MonthTotal
import com.example.moneymate.util.Dates
import java.util.Date

/** Grafik batang pemasukan dan pengeluaran per bulan. */
class MonthChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var currency = Currency.IDR

    /** Sudah dalam satuan terkecil dari [currency]. */
    private var totals: List<MonthTotal> = emptyList()
    private var selectedMonth: Date? = null
    private var onMonthClick: ((Date) -> Unit)? = null

    private val incomePaint = fill(R.color.chart_income)
    private val expensePaint = fill(R.color.chart_expense)
    private val highlightPaint = fill(R.color.bg_light)
    private val gridPaint = fill(R.color.divider_color).apply { strokeWidth = dp(1f) }
    private val labelPaint = fill(R.color.text_secondary).apply {
        textSize = sp(12f)
        typeface = ResourcesCompat.getFont(context, R.font.jakarta_regular)
    }
    private val selectedLabelPaint = fill(R.color.text_primary).apply {
        textSize = sp(12f)
        typeface = ResourcesCompat.getFont(context, R.font.jakarta_bold)
    }

    private val bar = RectF()
    private val barPath = Path()

    /** Bulan bisa diketuk jika [onMonthClick] diisi, dan [selected] diberi latar. */
    fun show(
        totals: List<MonthTotal>,
        currency: HomeCurrency,
        selected: Date? = null,
        onMonthClick: ((Date) -> Unit)? = null
    ) {
        this.currency = currency.currency
        this.totals = totals.map {
            it.copy(
                income = currency.fromRupiah(it.income), expense = currency.fromRupiah(it.expense)
            )
        }
        this.selectedMonth = selected
        this.onMonthClick = onMonthClick
        contentDescription = this.totals.joinToString("; ") {
            context.getString(
                R.string.chart_month_description,
                Dates.monthLabel(it.month), currency.currency.format(it.income),
                currency.currency.format(it.expense)
            )
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (totals.isEmpty()) return

        val top = axisMax(totals.maxOf { maxOf(it.income, it.expense) })
        val chartTop = labelPaint.textSize
        val chartBottom = height - labelPaint.textSize - dp(12f)
        drawHighlight(canvas)
        drawAxis(canvas, top, chartTop, chartBottom)

        val left = axisWidth(top)
        val slot = (width - left) / totals.size
        val barWidth = (slot * 0.28f).coerceAtMost(dp(20f))
        totals.forEachIndexed { index, total ->
            val center = left + slot * (index + 0.5f)
            fun heightOf(amount: Long) = (chartBottom - chartTop) * amount / top
            drawBar(canvas, center - dp(1f) - barWidth, barWidth, chartBottom,
                heightOf(total.income), incomePaint)
            drawBar(canvas, center + dp(1f), barWidth, chartBottom,
                heightOf(total.expense), expensePaint)

            val paint = if (isSelected(total)) selectedLabelPaint else labelPaint
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText(Dates.shortMonthLabel(total.month), center, height - dp(4f), paint)
        }
    }

    private fun drawHighlight(canvas: Canvas) {
        val index = totals.indexOfFirst(::isSelected)
        if (index < 0) return
        val left = axisWidth(axisMax(totals.maxOf { maxOf(it.income, it.expense) }))
        val slot = (width - left) / totals.size
        bar.set(left + slot * index, 0f, left + slot * (index + 1), height.toFloat())
        canvas.drawRoundRect(bar, dp(8f), dp(8f), highlightPaint)
    }

    private fun drawAxis(canvas: Canvas, top: Long, chartTop: Float, chartBottom: Float) {
        val left = axisWidth(top)
        labelPaint.textAlign = Paint.Align.RIGHT
        listOf(0L, top / 2, top).forEach { value ->
            val y = chartBottom - (chartBottom - chartTop) * value / top
            canvas.drawLine(left, y, width.toFloat(), y, gridPaint)
            canvas.drawText(
                currency.compact(value), left - dp(6f), y + labelPaint.textSize / 3, labelPaint
            )
        }
    }

    private fun drawBar(
        canvas: Canvas, left: Float, barWidth: Float, bottom: Float, barHeight: Float, paint: Paint
    ) {
        if (barHeight <= 0) return
        // Nominal kecil tetap terlihat sebagai garis tipis.
        bar.set(left, bottom - barHeight.coerceAtLeast(dp(2f)), left + barWidth, bottom)
        // Ujungnya melengkung penuh seperti logo.
        val radius = minOf(barWidth / 2, bar.height())
        val topCorners = floatArrayOf(radius, radius, radius, radius, 0f, 0f, 0f, 0f)
        barPath.rewind()
        barPath.addRoundRect(bar, topCorners, Path.Direction.CW)
        canvas.drawPath(barPath, paint)
    }

    private fun axisWidth(top: Long): Float =
        maxOf(
            labelPaint.measureText(currency.compact(top)),
            labelPaint.measureText(currency.compact(top / 2))
        ) + dp(8f)

    private fun isSelected(total: MonthTotal): Boolean =
        selectedMonth?.let { Dates.monthsBetween(it, total.month) == 0 } == true

    // Tidak ada klik untuk seluruh grafik. Tombol bulan di atasnya melakukan hal yang sama.
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val onClick = onMonthClick ?: return super.onTouchEvent(event)
        if (event.action == MotionEvent.ACTION_UP && totals.isNotEmpty()) {
            val left = axisWidth(axisMax(totals.maxOf { maxOf(it.income, it.expense) }))
            val index = ((event.x - left) / ((width - left) / totals.size)).toInt()
            if (event.x >= left) totals.getOrNull(index)?.let { onClick(it.month) }
        }
        return true
    }

    private fun fill(@ColorRes color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = ContextCompat.getColor(context, color)
    }

    private fun dp(value: Float): Float = toPixels(TypedValue.COMPLEX_UNIT_DIP, value)

    private fun sp(value: Float): Float = toPixels(TypedValue.COMPLEX_UNIT_SP, value)

    private fun toPixels(unit: Int, value: Float): Float =
        TypedValue.applyDimension(unit, value, resources.displayMetrics)

    companion object {

        /** Angka bulat terdekat di atas [largest], yang setengahnya juga mudah dibaca. */
        internal fun axisMax(largest: Long): Long {
            var step = 10L
            while (step * 10 < largest) step *= 10
            return listOf(1, 2, 4, 6, 8, 10).map { it * step }.first { it >= largest }
        }
    }
}
