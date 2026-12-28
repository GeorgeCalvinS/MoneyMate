package com.example.moneymate.util

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.IOException

object Photos {

    /** Cukup tajam untuk tulisan kecil di struk panjang, tanpa menghabiskan memori. */
    private const val MAX_SIDE = 3000

    /** Membuka foto dalam posisi tegak. Null jika filenya tidak ada atau bukan gambar. */
    fun load(resolver: ContentResolver, uri: Uri): Bitmap? = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }

        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(maxOf(bounds.outWidth, bounds.outHeight))
        }
        resolver.openInputStream(uri)
            ?.use { BitmapFactory.decodeStream(it, null, options) }
            ?.rotated(rotationOf(resolver, uri))
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        // Izin membaca foto pilihan bisa hilang setelah aplikasi ditutup Android.
        null
    }

    private fun sampleSize(longestSide: Int): Int {
        var size = 1
        while (longestSide / size > MAX_SIDE) size *= 2
        return size
    }

    private fun rotationOf(resolver: ContentResolver, uri: Uri): Int =
        resolver.openInputStream(uri)?.use { ExifInterface(it).rotationDegrees } ?: 0

    private fun Bitmap.rotated(degrees: Int): Bitmap {
        if (degrees == 0) return this
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(this, 0, 0, width, height, matrix, true)
    }
}
