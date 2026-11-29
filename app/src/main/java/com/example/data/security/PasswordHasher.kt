package com.example.data.security

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordHasher {
    private const val ITERATIONS = 12_000
    private const val KEY_LENGTH = 256

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun hashPassword(password: String, saltBase64: String): String {
        val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val hash = factory.generateSecret(spec).encoded
        return Base64.encodeToString(hash, Base64.NO_WRAP)
    }

    fun verify(password: String, saltBase64: String, expectedHashBase64: String): Boolean {
        val computed = hashPassword(password, saltBase64)
        return MessageDigest.isEqual(
            computed.toByteArray(Charsets.UTF_8),
            expectedHashBase64.toByteArray(Charsets.UTF_8)
        )
    }
}

object AvatarStorageHelper {
    data class ProcessedAvatar(
        val filePath: String,
        val base64Data: String
    )

    fun savePickedAvatar(context: Context, uri: Uri, accountKey: String): ProcessedAvatar? {
        return runCatching {
            val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return null

            val size = minOf(rawBitmap.width, rawBitmap.height)
            val xOffset = (rawBitmap.width - size) / 2
            val yOffset = (rawBitmap.height - size) / 2
            val square = Bitmap.createBitmap(rawBitmap, xOffset, yOffset, size, size)
            val scaled = Bitmap.createScaledBitmap(square, 256, 256, true)

            val avatarsDir = File(context.filesDir, "avatars").apply { mkdirs() }
            val safeName = accountKey.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val outFile = File(avatarsDir, "avatar_${safeName}.jpg")
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, fos)
            }

            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 76, baos)
            val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)

            if (square != rawBitmap) square.recycle()
            if (scaled != square) scaled.recycle()
            rawBitmap.recycle()

            ProcessedAvatar(filePath = outFile.absolutePath, base64Data = b64)
        }.getOrNull()
    }

    fun decodeAvatarBitmap(path: String?, base64Data: String?): Bitmap? {
        if (!path.isNullOrBlank()) {
            val file = File(path)
            if (file.exists()) {
                BitmapFactory.decodeFile(file.absolutePath)?.let { return it }
            }
        }
        if (!base64Data.isNullOrBlank()) {
            return runCatching {
                val bytes = Base64.decode(base64Data, Base64.NO_WRAP)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
        }
        return null
    }
}
