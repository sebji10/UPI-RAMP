package com.ipn.upiicsa.upiramp.ui.report

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object ImageStorageHelper {

    fun createTempCameraUri(context: Context): Uri {
        val tempDir = File(context.cacheDir, "camera_temp").apply { mkdirs() }
        val tempFile = File(tempDir, "capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
    }

    fun compressAndSaveAsWebP(context: Context, sourceUri: Uri): String? {
        return try {
            // 1. Leer dimensiones originales sin cargar el bitmap completo en RAM
            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, boundsOptions)
            }

            val maxDimension = 1280
            var sampleSize = 1
            while (
                boundsOptions.outWidth / sampleSize > maxDimension ||
                boundsOptions.outHeight / sampleSize > maxDimension
            ) {
                sampleSize *= 2
            }

            // 2. Decodificar imagen escalada
            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
            }
            val bitmap = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOptions)
            } ?: return null

            // 3. Guardar comprimida en WebP en almacenamiento interno persistente
            val outputDir = File(context.filesDir, "reported_ramps").apply { mkdirs() }
            val outputFile = File(outputDir, "rampa_${System.currentTimeMillis()}.webp")

            val compressFormat = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }

            FileOutputStream(outputFile).use { out ->
                bitmap.compress(compressFormat, 80, out)
            }
            bitmap.recycle()

            // Limpiar caché temporal de cámara
            File(context.cacheDir, "camera_temp").deleteRecursively()

            Uri.fromFile(outputFile).toString()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}