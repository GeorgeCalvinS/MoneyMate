package com.example.moneymate.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.example.moneymate.R
import com.example.moneymate.model.Currency
import com.example.moneymate.model.HomeCurrency
import com.example.moneymate.model.MonthSpending
import com.example.moneymate.model.MonthlyBudget
import com.example.moneymate.model.RecurringBill
import com.example.moneymate.ui.lock.AppLock
import com.example.moneymate.ui.recurring.dueLabel
import com.example.moneymate.ui.reminder.BillReminders
import com.example.moneymate.util.Dates
import org.json.JSONObject
import java.util.Date

/**
 * Widget di layar utama HP: sisa anggaran bulan ini dan tagihan terdekat.
 *
 * Isinya dibaca dari salinan di HP, yang diperbarui selama aplikasi terbuka. Jadi widget ini
 * tidak perlu internet dan tidak membuka database sendiri.
 */
class HomeWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        ids.forEach { manager.updateAppWidget(it, render(context, manager.getAppWidgetOptions(it))) }

    /** Dipanggil saat ukurannya diubah. */
    override fun onAppWidgetOptionsChanged(
        context: Context, manager: AppWidgetManager, id: Int, options: Bundle
    ) = manager.updateAppWidget(id, render(context, options))

    companion object {
        private const val KEY_SPENDING = "spending"

        /** Tinggi bagian anggaran dan satu baris tagihan, dalam dp. */
        private const val BUDGET_HEIGHT = 112
        private const val BILL_HEIGHT = 24

        private val billRows = listOf(
            Triple(R.id.rowBill1, R.id.tvBillName1, R.id.tvBillDue1),
            Triple(R.id.rowBill2, R.id.tvBillName2, R.id.tvBillDue2),
            Triple(R.id.rowBill3, R.id.tvBillName3, R.id.tvBillDue3)
        )

        fun update(context: Context, spending: MonthSpending) {
            preferences(context).edit { putString(KEY_SPENDING, toJson(spending)) }
            refresh(context)
        }

        /** Dipanggil saat logout. */
        fun clear(context: Context) {
            preferences(context).edit { remove(KEY_SPENDING) }
            refresh(context)
        }

        /** Menggambar ulang semua widget yang dipasang. */
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, HomeWidget::class.java))
            HomeWidget().onUpdate(context, manager, ids)
        }

        private fun render(context: Context, options: Bundle): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_home)
            views.setOnClickPendingIntent(
                android.R.id.background,
                PendingIntent.getActivity(
                    context, 0,
                    context.packageManager.getLaunchIntentForPackage(context.packageName),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            val spending = preferences(context).getString(KEY_SPENDING, null)?.let(::fromJson)
            views.show(R.id.groupContent, spending != null)
            views.show(R.id.tvWidgetEmpty, spending == null)
            if (spending != null) {
                // Di layar utama, nominalnya tidak boleh melewati kunci aplikasi.
                val isHidden = AppLock.isEnabled
                views.showSpending(context, spending, isHidden)
                views.showBills(context, spending.currency, options, isHidden)
            }
            return views
        }

        private fun RemoteViews.showSpending(
            context: Context, spending: MonthSpending, isHidden: Boolean
        ) {
            val now = Date()
            val expense = spending.expenseIn(now)
            val budget = spending.budget
            val isOver = budget != null && budget.isOver(expense)
            setTextViewText(
                R.id.tvWidgetLabel,
                context.getString(
                    when {
                        budget == null -> R.string.widget_spent
                        isOver && !isHidden -> R.string.widget_over
                        else -> R.string.widget_left
                    },
                    Dates.monthLabel(now)
                )
            )
            val amount = when {
                budget == null -> expense
                isOver -> -budget.remaining(expense)
                else -> budget.remaining(expense)
            }
            setTextViewText(
                R.id.tvWidgetAmount,
                if (isHidden) {
                    context.getString(R.string.widget_hidden)
                } else {
                    spending.currency.format(amount)
                }
            )
            setTextColor(
                R.id.tvWidgetAmount,
                ContextCompat.getColor(
                    context,
                    if (isOver && !isHidden) R.color.danger_text else R.color.text_primary
                )
            )
            show(R.id.progressWidget, budget != null && !isHidden)
            val percent = budget?.usedPercent(expense)?.coerceAtMost(100) ?: 0
            setProgressBar(R.id.progressWidget, 100, percent, false)
        }

        private fun RemoteViews.showBills(
            context: Context, currency: HomeCurrency, options: Bundle, isHidden: Boolean
        ) {
            val bills = BillReminders.savedBills(context).take(rowsThatFit(options))
            billRows.forEachIndexed { index, (row, name, due) ->
                val bill = bills.getOrNull(index)
                show(row, bill != null)
                if (bill != null) {
                    setTextViewText(name, bill.name)
                    setTextViewText(due, dueText(context, bill, currency, isHidden))
                }
            }
        }

        private fun dueText(
            context: Context, bill: RecurringBill, currency: HomeCurrency, isHidden: Boolean
        ): String {
            val due = context.dueLabel(bill, Date())
            return if (isHidden) {
                due
            } else {
                context.getString(R.string.widget_bill, due, currency.format(bill.amount))
            }
        }

        private fun rowsThatFit(options: Bundle): Int {
            val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
            // Ada layar utama yang tidak memberi tahu ukurannya.
            if (height == 0) return billRows.size
            return ((height - BUDGET_HEIGHT) / BILL_HEIGHT).coerceIn(0, billRows.size)
        }

        private fun RemoteViews.show(id: Int, isVisible: Boolean) =
            setViewVisibility(id, if (isVisible) View.VISIBLE else View.GONE)

        private fun preferences(context: Context): SharedPreferences =
            context.getSharedPreferences("widget", Context.MODE_PRIVATE)

        private fun toJson(spending: MonthSpending): String = JSONObject()
            .put("month", spending.monthKey)
            .put("expense", spending.expense)
            .put("budget", spending.budget?.amount ?: 0)
            .put("currency", spending.currency.currency.name)
            .put("rate", spending.currency.rupiahPerUnit)
            .toString()

        private fun fromJson(json: String): MonthSpending {
            val data = JSONObject(json)
            return MonthSpending(
                monthKey = data.getString("month"),
                expense = data.getLong("expense"),
                budget = data.getLong("budget").takeIf { it > 0 }?.let(::MonthlyBudget),
                currency = Currency.fromCode(data.getString("currency"))
                    ?.let { HomeCurrency(it, data.getDouble("rate")) }
                    ?: HomeCurrency.RUPIAH
            )
        }
    }
}
