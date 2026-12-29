package com.example.core.database

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.feature.shooting.decodeResizedShootingBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private const val TAG = "LocalAvatarStorage"

object LocalAvatarStorage {

    private fun avatarFile(context: Context, userId: String): File {
        val safeUid = userId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(context.applicationContext.filesDir, "profile_avatar_$safeUid.jpg")
    }

    suspend fun loadAvatar(context: Context, userId: String): Bitmap? = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext null
        val file = avatarFile(context, userId)
        if (!file.exists()) return@withContext null
        runCatching {
            BitmapFactory.decodeFile(file.absolutePath)
        }.onFailure {
            Log.e(TAG, "Failed to load saved local avatar", it)
        }.getOrNull()
    }

    suspend fun saveAvatarFromUri(context: Context, userId: String, uri: Uri): Bitmap? {
        val bitmap = decodeResizedShootingBitmap(context, uri) ?: return null
        return withContext(Dispatchers.IO) {
            runCatching {
                val file = avatarFile(context, userId)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
                }
                bitmap
            }.onFailure {
                Log.e(TAG, "Failed to save local avatar", it)
            }.getOrNull()
        }
    }

    suspend fun deleteAvatar(context: Context, userId: String): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext false
        val file = avatarFile(context, userId)
        if (file.exists()) file.delete() else true
    }
}
