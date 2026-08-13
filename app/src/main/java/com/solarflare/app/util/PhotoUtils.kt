package com.solarflare.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.InputStream

object PhotoUtils {

    /**
     * Resizes and compresses an image from a Uri.
     * Returns a ByteArray ready for upload to Firebase Storage.
     * Target: ~1080p width/height, 70% JPEG quality.
     */
    fun compressImage(context: Context, uri: Uri, maxWidth: Int = 1080, maxHeight: Int = 1080): ByteArray? {
        return try {
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeStream(inputStream, null, options)
            inputStream?.close()

            // Calculate scale
            var scale = 1
            while (options.outWidth / scale / 2 >= maxWidth && options.outHeight / scale / 2 >= maxHeight) {
                scale *= 2
            }

            // Decode with scale
            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = scale
            }
            val scaledStream: InputStream? = context.contentResolver.openInputStream(uri)
            var bitmap = BitmapFactory.decodeStream(scaledStream, null, decodeOptions)
            scaledStream?.close()

            if (bitmap == null) return null

            // Fix rotation if needed
            bitmap = fixRotation(context, uri, bitmap)

            // Final resize to exact max bounds if still too large
            if (bitmap.width > maxWidth || bitmap.height > maxHeight) {
                val ratio = Math.min(maxWidth.toFloat() / bitmap.width, maxHeight.toFloat() / bitmap.height)
                val finalWidth = (bitmap.width * ratio).toInt()
                val finalHeight = (bitmap.height * ratio).toInt()
                bitmap = Bitmap.createScaledBitmap(bitmap, finalWidth, finalHeight, true)
            }

            val outputStream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 70, outputStream)
            outputStream.toByteArray()
        } catch (e: Exception) {
            null
        }
    }

    private fun fixRotation(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return bitmap
            val exif = ExifInterface(inputStream)
            val orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            inputStream.close()

            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                else -> return bitmap
            }

            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (e: Exception) {
            bitmap
        }
    }
}
