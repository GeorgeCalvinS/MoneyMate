package com.example.moneymate.ui.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Dijalankan oleh alarm, dan setelah HP menyala, jamnya berubah, atau aplikasi diperbarui. */
class BillReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) = BillReminders.check(context)
}
