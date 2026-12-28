package com.example.moneymate.util

import androidx.annotation.StringRes
import com.example.moneymate.R
import com.example.moneymate.model.ProfileType
import com.example.moneymate.model.UserRole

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
