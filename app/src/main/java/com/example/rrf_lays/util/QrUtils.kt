package com.example.rrf_lays.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

object QrUtils {
    fun produkPayload(id: Long) = "rengginangsabit://produk/$id"
    fun outletPayload(id: Long) = "rengginangsabit://outlet/$id"

    fun createQR(text: String, size: Int = 600): Bitmap {
        val hints = mapOf<EncodeHintType, Any>(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.MARGIN to 1
        )
        val bitMatrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints)
        val width = bitMatrix.width
        val height = bitMatrix.height
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
        for (x in 0 until width) {
            for (y in 0 until height) {
                bmp.setPixel(x, y, if (bitMatrix.get(x, y)) Color.rgb(16, 24, 40) else Color.WHITE)
            }
        }
        return bmp
    }

    fun parsePayload(raw: String): Pair<String, Long>? {
        if (!raw.startsWith("rengginangsabit://")) return null
        val clean = raw.trimEnd('/')
        val parts = clean.split("/")
        if (parts.size >= 4) {
            val type = parts[2] // "produk" or "outlet"
            val id = parts[3].toLongOrNull() ?: return null
            return Pair(type, id)
        }
        return null
    }

    fun buildLabelBitmap(qr: Bitmap, title: String, subtitle: String): Bitmap {
        val width = 800
        val height = 1000
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        val qrSize = 500
        val scaledQr = Bitmap.createScaledBitmap(qr, qrSize, qrSize, false)
        val left = (width - qrSize) / 2f
        val top = 80f
        canvas.drawBitmap(scaledQr, left, top, null)

        val titlePaint = Paint().apply {
            color = Color.rgb(16, 24, 40)
            textSize = 40f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }

        val subtitlePaint = Paint().apply {
            color = Color.rgb(102, 112, 133)
            textSize = 28f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }

        val brandPaint = Paint().apply {
            color = Color.rgb(212, 167, 44) // Sabit Gold
            textSize = 24f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }

        val centerX = width / 2f
        var currentY = top + qrSize + 70f

        canvas.drawText(title, centerX, currentY, titlePaint)
        currentY += 50f

        canvas.drawText(subtitle, centerX, currentY, subtitlePaint)
        currentY += 90f

        canvas.drawText("Rengginang Sabit", centerX, currentY, brandPaint)

        return bitmap
    }

    fun saveBitmapToGallery(context: Context, bitmap: Bitmap, fileName: String): Uri? {
        val fos: OutputStream?
        var imageUri: Uri? = null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "$fileName.png")
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/RengginangSabit")
            }
            imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            fos = imageUri?.let { resolver.openOutputStream(it) }
        } else {
            val imagesDir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "RengginangSabit")
            if (!imagesDir.exists()) imagesDir.mkdirs()
            val image = File(imagesDir, "$fileName.png")
            fos = FileOutputStream(image)
            imageUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", image)
        }

        fos?.use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        return imageUri
    }

    fun shareBitmap(context: Context, bitmap: Bitmap, title: String) {
        try {
            val cachePath = File(context.cacheDir, "qr")
            if (!cachePath.exists()) cachePath.mkdirs()
            val file = File(cachePath, "qr_${System.currentTimeMillis()}.png")
            val stream = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            stream.close()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Bagikan QR Code"))
        } catch (_: Exception) {
        }
    }
}
