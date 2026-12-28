package com.example.moneymate.util

import android.content.Context
import androidx.annotation.StringRes
import com.example.moneymate.R
import com.example.moneymate.model.ProfileType
import com.example.moneymate.model.UserRole
import java.util.Date

@get:StringRes
val UserRole.labelRes: Int
    get() = when (this) {
        UserRole.USER -> R.string.role_user
        UserRole.VIP -> R.string.role_vip
        UserRole.ADMIN -> R.string.role_admin
    }

@get:StringRes
val ProfileType.labelRes: Int
    get() = when (this) {
        ProfileType.GENERAL -> R.string.profile_general
        ProfileType.STUDENT -> R.string.profile_student
    }

/** Hari ini, Kemarin, atau tanggal yang ditulis oleh [other]. */
fun Context.dayLabel(date: Date, other: (Date) -> String): String {
    val now = Date()
    return when {
        Dates.isSameDay(date, now) -> getString(R.string.today)
        Dates.isSameDay(date, Dates.dayBefore(now)) -> getString(R.string.yesterday)
        else -> other(date)
    }
}
