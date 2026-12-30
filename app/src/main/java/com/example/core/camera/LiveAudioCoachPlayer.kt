package com.example.core.camera

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class DecodedPcmAudio(
    val pcmBytes: ByteArray,
    val sampleRateHz: Int = 24_000,
    val channelCount: Int = 1,
    val mimeType: String = "audio/pcm"
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DecodedPcmAudio) return false
        return sampleRateHz == other.sampleRateHz &&
            channelCount == other.channelCount &&
            mimeType == other.mimeType &&
            pcmBytes.contentEquals(other.pcmBytes)
    }

    override fun hashCode(): Int {
        var result = pcmBytes.contentHashCode()
        result = 31 * result + sampleRateHz
        result = 31 * result + channelCount
        result = 31 * result + mimeType.hashCode()
        return result
    }
}

/**
 * Decodes either WAV (44-byte+ RIFF container from Gemini 3.8 TTS) or raw 16-bit PCM
 * (`audio/pcm` / `audio/l16` from Gemini 3.1 TTS) into uniform 16-bit PCM sample bytes.
 */
fun parseTtsAudioPayload(rawBytes: ByteArray, mimeType: String): DecodedPcmAudio {
    if (rawBytes.size > 44 &&
        rawBytes[0] == 'R'.code.toByte() &&
        rawBytes[1] == 'I'.code.toByte() &&
        rawBytes[2] == 'F'.code.toByte() &&
        rawBytes[3] == 'F'.code.toByte() &&
        rawBytes[8] == 'W'.code.toByte() &&
        rawBytes[9] == 'A'.code.toByte() &&
        rawBytes[10] == 'V'.code.toByte() &&
        rawBytes[11] == 'E'.code.toByte()
    ) {
        var offset = 12
        var sampleRate = 24_000
        var channels = 1
        var dataOffset = 44
        var dataSize = rawBytes.size - 44

        while (offset + 8 <= rawBytes.size) {
            val chunkId = String(rawBytes, offset, 4, Charsets.US_ASCII)
            val chunkSize = ByteBuffer.wrap(rawBytes, offset + 4, 4)
                .order(ByteOrder.LITTLE_ENDIAN)
                .int
            if (chunkSize < 0) break

            if (chunkId == "fmt " && offset + 8 + 16 <= rawBytes.size) {
                channels = ByteBuffer.wrap(rawBytes, offset + 10, 2)
                    .order(ByteOrder.LITTLE_ENDIAN)
                    .short.toInt().coerceIn(1, 2)
                sampleRate = ByteBuffer.wrap(rawBytes, offset + 12, 4)
                    .order(ByteOrder.LITTLE_ENDIAN)
                    .int.coerceIn(8_000, 96_000)
            } else if (chunkId == "data") {
                dataOffset = offset + 8
                dataSize = chunkSize.coerceAtMost(rawBytes.size - dataOffset)
                break
            }
            val padded = if (chunkSize % 2 == 1) chunkSize + 1 else chunkSize
            offset += 8 + padded
        }

        val pcm = rawBytes.copyOfRange(dataOffset, (dataOffset + dataSize).coerceAtMost(rawBytes.size))
        return DecodedPcmAudio(
            pcmBytes = pcm,
            sampleRateHz = sampleRate,
            channelCount = channels,
            mimeType = mimeType
        )
    }

    val rateMatch = Regex("rate=(\\d+)").find(mimeType.lowercase())
    val parsedRate = rateMatch?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(8_000, 96_000) ?: 24_000
    return DecodedPcmAudio(
        pcmBytes = rawBytes,
        sampleRateHz = parsedRate,
        channelCount = 1,
        mimeType = mimeType
    )
}

/**
 * Plays synthesized Firebase AI TTS PCM clips cleanly over Android's AudioTrack
 * without blocking UI or leaking native audio resources.
 */
class LiveAudioCoachPlayer {
    @Volatile
    private var activeTrack: AudioTrack? = null

    suspend fun play(audio: DecodedPcmAudio) = withContext(Dispatchers.IO) {
        if (audio.pcmBytes.size < 2) return@withContext
        stopAndRelease()

        val channelConfig = if (audio.channelCount == 2) {
            AudioFormat.CHANNEL_OUT_STEREO
        } else {
            AudioFormat.CHANNEL_OUT_MONO
        }
        val evenByteCount = audio.pcmBytes.size - (audio.pcmBytes.size % 2)
        if (evenByteCount <= 0) return@withContext

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(audio.sampleRateHz)
                    .setChannelMask(channelConfig)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(evenByteCount)
            .build()

        activeTrack = track
        try {
            track.write(audio.pcmBytes, 0, evenByteCount)
            track.play()
            val bytesPerSecond = audio.sampleRateHz * audio.channelCount * 2L
            val durationMs = ((evenByteCount * 1000L) / bytesPerSecond.coerceAtLeast(1L))
                .coerceIn(250L, 12_000L)
            delay(durationMs + 120L)
        } finally {
            runCatching {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.stop()
                }
            }
            runCatching { track.release() }
            if (activeTrack === track) {
                activeTrack = null
            }
        }
    }

    fun stopAndRelease() {
        val current = activeTrack
        activeTrack = null
        if (current != null) {
            runCatching {
                if (current.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    current.stop()
                }
            }
            runCatching { current.release() }
        }
    }
}
