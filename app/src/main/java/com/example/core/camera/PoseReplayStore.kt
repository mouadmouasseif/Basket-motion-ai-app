package com.example.core.camera

import android.content.Context
import com.example.core.ai.RecordedSessionReplay
import com.example.core.ai.downsampleReplayFrames
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class PoseReplayStore(context: Context) {

    private val replayDir = File(context.applicationContext.filesDir, "pose_replays").apply {
        if (!exists()) mkdirs()
    }

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun saveReplay(replay: RecordedSessionReplay): Boolean = withContext(Dispatchers.IO) {
        if (replay.sessionId.isBlank() || replay.frames.isEmpty()) return@withContext false
        runCatching {
            val trimmed = replay.copy(
                frames = downsampleReplayFrames(replay.frames, MAX_REPLAY_FRAMES)
            )
            val safeName = sanitizeFileName(trimmed.sessionId)
            val file = File(replayDir, "$safeName.json")
            file.writeText(json.encodeToString(trimmed))
            true
        }.getOrDefault(false)
    }

    suspend fun loadReplay(sessionId: String): RecordedSessionReplay? = withContext(Dispatchers.IO) {
        if (sessionId.isBlank()) return@withContext null
        runCatching {
            val file = File(replayDir, "${sanitizeFileName(sessionId)}.json")
            if (!file.exists()) return@withContext null
            json.decodeFromString<RecordedSessionReplay>(file.readText())
        }.getOrNull()
    }

    suspend fun listRecordedSessionIds(): Set<String> = withContext(Dispatchers.IO) {
        runCatching {
            replayDir.listFiles()
                ?.filter { it.isFile && it.extension == "json" }
                ?.map { it.nameWithoutExtension }
                ?.toSet()
                .orEmpty()
        }.getOrDefault(emptySet())
    }

    suspend fun listAllReplays(): List<RecordedSessionReplay> = withContext(Dispatchers.IO) {
        runCatching {
            replayDir.listFiles()
                ?.filter { it.isFile && it.extension == "json" }
                ?.sortedByDescending { it.lastModified() }
                ?.mapNotNull { file ->
                    runCatching { json.decodeFromString<RecordedSessionReplay>(file.readText()) }.getOrNull()
                }
                .orEmpty()
        }.getOrDefault(emptyList())
    }

    suspend fun deleteReplay(sessionId: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(replayDir, "${sanitizeFileName(sessionId)}.json")
            if (file.exists()) file.delete() else false
        }.getOrDefault(false)
    }

    private fun sanitizeFileName(id: String): String =
        id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(96)

    companion object {
        const val MAX_REPLAY_FRAMES = 600
    }
}
