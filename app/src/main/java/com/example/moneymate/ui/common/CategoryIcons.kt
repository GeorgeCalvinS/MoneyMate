package com.example.moneymate.ui.common

import android.content.res.ColorStateList
import android.view.Gravity
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import com.example.moneymate.R
import com.example.moneymate.model.Category

/** Gambar garis untuk satu emoji, dan warna latarnya. */
private class CategoryLook(@param:DrawableRes val icon: Int, @param:ColorRes val tint: Int)

/**
 * Kategori disimpan dengan emoji. Emoji kategori bawaan diganti gambar garis agar seragam, dan
 * emoji lain yang dipilih admin ditampilkan apa adanya.
 */
private val looks = mapOf(
    "🍜" to CategoryLook(R.drawable.ic_cat_food, R.color.tint_peach),
    "🛵" to CategoryLook(R.drawable.ic_cat_transport, R.color.tint_mint),
    "🏠" to CategoryLook(R.drawable.ic_cat_home, R.color.tint_lemon),
    "📚" to CategoryLook(R.drawable.ic_cat_study, R.color.tint_blue),
    "📱" to CategoryLook(R.drawable.ic_cat_phone, R.color.tint_mint),
    "🎬" to CategoryLook(R.drawable.ic_cat_fun, R.color.tint_peach),
    "🛒" to CategoryLook(R.drawable.ic_cat_shopping, R.color.tint_lemon),
    "🏷️" to CategoryLook(R.drawable.ic_category, R.color.tint_blue),
    "👛" to CategoryLook(R.drawable.ic_cat_wallet, R.color.tint_blue),
    "🎓" to CategoryLook(R.drawable.ic_cat_scholarship, R.color.tint_lemon),
    "💼" to CategoryLook(R.drawable.ic_cat_work, R.color.tint_mint),
    "💰" to CategoryLook(R.drawable.ic_cat_money, R.color.tint_peach),
    "💡" to CategoryLook(R.drawable.ic_cat_bill, R.color.tint_lemon),
    "💊" to CategoryLook(R.drawable.ic_cat_health, R.color.tint_mint),
    "🎁" to CategoryLook(R.drawable.ic_cat_gift, R.color.tint_peach),
    "🏪" to CategoryLook(R.drawable.ic_cat_shop, R.color.tint_blue),
    "🤝" to CategoryLook(R.drawable.ic_split_bill, R.color.tint_mint)
)

/** Menampilkan ikon kategori dan mengembalikan warna latar yang cocok untuknya. */
@ColorInt
fun TextView.showIcon(category: Category): Int {
    val look = looks[category.icon]
    text = if (look == null) category.icon else ""
    foreground = look?.let { ContextCompat.getDrawable(context, it.icon) }
    foregroundGravity = Gravity.CENTER
    val tint = ContextCompat.getColor(context, look?.tint ?: R.color.tint_blue)
    backgroundTintList = ColorStateList.valueOf(tint)
    return tint
}
