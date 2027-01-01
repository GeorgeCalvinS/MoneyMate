package com.example.moneymate.ui.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import androidx.annotation.StringRes
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.content.getSystemService
import com.example.moneymate.R
import com.example.moneymate.model.BillCycle
import com.example.moneymate.model.RecurringBill
import com.example.moneymate.model.nextReminder
import com.example.moneymate.model.toRemind
import com.example.moneymate.ui.widget.HomeWidget
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date

/**
 * Pengingat tagihan rutin lewat notifikasi HP, tanpa server.
 *
 * Tagihannya disalin ke HP setiap kali berubah, jadi pengingatnya tetap muncul saat aplikasi
 * tertutup dan saat offline. Hanya satu alarm yang dipasang, yaitu untuk pengingat terdekat.
 */
object BillReminders {

    private const val CHANNEL = "bills"
    private const val KEY_BILLS = "bills"
    private const val KEY_LAST_CHECK = "last_check"
    private const val KEY_ASKED_PERMISSION = "asked_permission"

    fun update(context: Context, bills: List<RecurringBill>) {
        preferences(context).edit {
            putString(KEY_BILLS, toJson(bills))
            if (KEY_LAST_CHECK !in preferences(context)) putLong(KEY_LAST_CHECK, Date().time)
        }
        schedule(context, bills, Date())
        HomeWidget.refresh(context)
    }

    /** Dipanggil saat logout. */
    fun clear(context: Context) {
        preferences(context).edit {
            remove(KEY_BILLS)
            remove(KEY_LAST_CHECK)
        }
        schedule(context, emptyList(), Date())
        NotificationManagerCompat.from(context).cancelAll()
    }

    /** Menampilkan pengingat yang sudah waktunya, lalu memasang alarm berikutnya. */
    fun check(context: Context) {
        val preferences = preferences(context)
        val bills = savedBills(context)
        val now = Date()
        val lastCheck = Date(preferences.getLong(KEY_LAST_CHECK, now.time))
        preferences.edit { putLong(KEY_LAST_CHECK, now.time) }

        val (today, tomorrow) = bills.toRemind(since = lastCheck, now = now)
            .partition { it.daysLeft(now) == 0 }
        notify(context, R.string.reminder_today, today)
        notify(context, R.string.reminder_tomorrow, tomorrow)
        schedule(context, bills, now)
        // "Besok" di widget sudah menjadi "hari ini".
        HomeWidget.refresh(context)
    }

    /** Tagihan yang terakhir disalin ke HP ini. */
    fun savedBills(context: Context): List<RecurringBill> =
        fromJson(preferences(context).getString(KEY_BILLS, null) ?: "[]")

    fun hasAskedPermission(context: Context): Boolean =
        preferences(context).getBoolean(KEY_ASKED_PERMISSION, false)

    fun setAskedPermission(context: Context) =
        preferences(context).edit { putBoolean(KEY_ASKED_PERMISSION, true) }

    private fun schedule(context: Context, bills: List<RecurringBill>, now: Date) {
        val alarms = context.getSystemService<AlarmManager>() ?: return
        val intent = PendingIntent.getBroadcast(
            context, 0, Intent(context, BillReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val next = bills.nextReminder(now)
        if (next == null) {
            alarms.cancel(intent)
        } else {
            // Boleh terlambat beberapa menit, jadi tidak perlu izin alarm khusus.
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.time, intent)
        }
    }

    /** Hanya nama tagihannya. Nominalnya baru terlihat setelah aplikasi dibuka. */
    private fun notify(context: Context, @StringRes title: Int, bills: List<RecurringBill>) {
        if (bills.isEmpty()) return
        val permission =
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
        if (permission != PackageManager.PERMISSION_GRANTED) return

        val manager = NotificationManagerCompat.from(context)
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(context.getString(R.string.reminder_channel))
                .build()
        )
        val names = bills.joinToString { it.name }
        val openApp = PendingIntent.getActivity(
            context, 0, context.packageManager.getLaunchIntentForPackage(context.packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        manager.notify(
            title,
            NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(ContextCompat.getColor(context, R.color.brand_blue))
                .setContentTitle(context.getString(title))
                .setContentText(names)
                .setStyle(NotificationCompat.BigTextStyle().bigText(names))
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setContentIntent(openApp)
                .setAutoCancel(true)
                .build()
        )
    }

    private fun preferences(context: Context): SharedPreferences =
        context.getSharedPreferences("bill_reminders", Context.MODE_PRIVATE)

    private fun toJson(bills: List<RecurringBill>): String = JSONArray(
        bills.map {
            JSONObject()
                .put("id", it.id)
                .put("name", it.name)
                .put("amount", it.amount)
                .put("cycle", it.cycle.key)
                .put("dueDate", it.dueDate.time)
        }
    ).toString()

    private fun fromJson(json: String): List<RecurringBill> {
        val array = JSONArray(json)
        return List(array.length()) { index ->
            val bill = array.getJSONObject(index)
            RecurringBill(
                id = bill.getString("id"),
                name = bill.getString("name"),
                amount = bill.getLong("amount"),
                categoryId = "",
                cycle = BillCycle.fromKey(bill.getString("cycle")) ?: BillCycle.MONTHLY,
                dueDate = Date(bill.getLong("dueDate"))
            )
        }
    }
}
