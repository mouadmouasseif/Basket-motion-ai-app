package com.example

import com.example.core.ai.LiveFormCueType
import com.example.core.ai.LiveVoiceCueCoordinator
import com.example.core.ai.ShootingPhase
import com.example.core.ai.ShootingTelemetry
import com.example.core.ai.VisionLiveState
import com.example.core.ai.VisionMode
import com.example.core.ai.localizedVoiceCueText
import com.example.core.camera.parseTtsAudioPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class LiveVoiceCueSelectorTest {

    @Test
    fun elbowFlaredDuringLoading_emitsKeepElbowTuckedAndEnforcesCooldown() {
        val coordinator = LiveVoiceCueCoordinator(
            minGlobalCooldownMs = 7500L,
            postShotCooldownMs = 4500L,
            sameCueRepeatCooldownMs = 15000L
        )

        val state = VisionLiveState(
            mode = VisionMode.SHOOTING,
            personDetected = true,
            shooting = ShootingTelemetry(
                phase = ShootingPhase.LOADING,
                elbowAngleDeg = 128f,
                kneeAngleDeg = 124f,
                torsoTiltDeg = 4f
            )
        )

        val firstCue = coordinator.evaluate(state, nowMs = 10_000L, languageCode = "en")
        assertNotNull(firstCue)
        assertEquals(LiveFormCueType.ELBOW_TUCK, firstCue!!.cueType)
        assertEquals("Keep your elbow tucked!", firstCue.spokenText)

        // Within global cooldown -> suppressed
        val withinCooldown = coordinator.evaluate(state, nowMs = 14_000L, languageCode = "en")
        assertNull(withinCooldown)

        // Past global cooldown (8s), still inside same-cue repeat cooldown (15s) -> suppressed
        val sameCueTooSoon = coordinator.evaluate(state, nowMs = 18_000L, languageCode = "en")
        assertNull(sameCueTooSoon)

        // Different issue (stiff knees) after global cooldown -> allowed
        val kneeState = state.copy(
            shooting = state.shooting.copy(elbowAngleDeg = 92f, kneeAngleDeg = 166f)
        )
        val kneeCue = coordinator.evaluate(kneeState, nowMs = 18_200L, languageCode = "en")
        assertNotNull(kneeCue)
        assertEquals(LiveFormCueType.KNEE_LOAD, kneeCue!!.cueType)
    }

    @Test
    fun postShotLowReleaseScore_triggersReleaseExtensionOrLockedPraise() {
        val coordinator = LiveVoiceCueCoordinator()
        val shotCompleteLowRelease = VisionLiveState(
            mode = VisionMode.SHOOTING,
            personDetected = true,
            shooting = ShootingTelemetry(
                phase = ShootingPhase.IDLE,
                shotsDetected = 1,
                lastShotScore = 75,
                balanceScore = 88,
                kneeScore = 86,
                elbowScore = 85,
                releaseScore = 60,
                followThroughScore = 82
            )
        )

        val cue = coordinator.evaluate(shotCompleteLowRelease, nowMs = 20_000L, languageCode = "fr")
        assertNotNull(cue)
        assertEquals(LiveFormCueType.RELEASE_EXTENSION, cue!!.cueType)
        assertEquals(localizedVoiceCueText(LiveFormCueType.RELEASE_EXTENSION, "fr"), cue.spokenText)

        val cleanShot = VisionLiveState(
            mode = VisionMode.SHOOTING,
            personDetected = true,
            shooting = ShootingTelemetry(
                phase = ShootingPhase.IDLE,
                shotsDetected = 2,
                lastShotScore = 93,
                balanceScore = 92,
                kneeScore = 90,
                elbowScore = 91,
                releaseScore = 95,
                followThroughScore = 92
            )
        )
        val praiseCue = coordinator.evaluate(cleanShot, nowMs = 25_000L, languageCode = "ar")
        assertNotNull(praiseCue)
        assertEquals(LiveFormCueType.FORM_LOCKED, praiseCue!!.cueType)
        assertTrue(praiseCue.spokenText.isNotBlank())
    }

    @Test
    fun parseTtsAudioPayload_supportsBothWavContainerAndRawPcm() {
        val rawPcm = ByteArray(16) { it.toByte() }
        val parsedRaw = parseTtsAudioPayload(rawPcm, "audio/l16;rate=24000")
        assertEquals(24_000, parsedRaw.sampleRateHz)
        assertEquals(1, parsedRaw.channelCount)
        assertTrue(parsedRaw.pcmBytes.contentEquals(rawPcm))

        val samplePcm = ByteArray(8) { (it + 10).toByte() }
        val wavBuffer = ByteBuffer.allocate(44 + samplePcm.size).order(ByteOrder.LITTLE_ENDIAN)
        wavBuffer.put("RIFF".toByteArray(Charsets.US_ASCII))
        wavBuffer.putInt(36 + samplePcm.size)
        wavBuffer.put("WAVE".toByteArray(Charsets.US_ASCII))
        wavBuffer.put("fmt ".toByteArray(Charsets.US_ASCII))
        wavBuffer.putInt(16)
        wavBuffer.putShort(1) // PCM
        wavBuffer.putShort(1) // mono
        wavBuffer.putInt(24_000) // sample rate
        wavBuffer.putInt(48_000) // byte rate
        wavBuffer.putShort(2) // block align
        wavBuffer.putShort(16) // bits per sample
        wavBuffer.put("data".toByteArray(Charsets.US_ASCII))
        wavBuffer.putInt(samplePcm.size)
        wavBuffer.put(samplePcm)

        val parsedWav = parseTtsAudioPayload(wavBuffer.array(), "audio/wav")
        assertEquals(24_000, parsedWav.sampleRateHz)
        assertEquals(1, parsedWav.channelCount)
        assertTrue(parsedWav.pcmBytes.contentEquals(samplePcm))
    }

    @Test
    fun dribblingAndMovesVoiceCues_adaptToWeakHandAndMoveFootwork() {
        val coordinator = LiveVoiceCueCoordinator()

        // Right-handed player neglecting weak (left) hand
        val dribbleRightPref = VisionLiveState(
            mode = VisionMode.DRIBBLING,
            preferRightHand = true,
            personDetected = true,
            dribbling = com.example.core.ai.DribblingTelemetry(
                totalReps = 8,
                rightHandReps = 8,
                leftHandReps = 0,
                dominantHandReps = 8,
                weakHandReps = 0,
                dribbleHeightRatio = 0.20f,
                dribblesPerMinute = 110
            )
        )
        val cueRightPref = coordinator.evaluate(dribbleRightPref, nowMs = 30_000L, languageCode = "en")
        assertNotNull(cueRightPref)
        assertEquals(LiveFormCueType.DRIBBLE_WEAK_HAND, cueRightPref!!.cueType)
        assertTrue(cueRightPref.spokenText.contains("left", ignoreCase = true))

        // Left-handed player neglecting weak (right) hand
        coordinator.reset()
        val cueLeftPref = coordinator.evaluate(
            dribbleRightPref.copy(preferRightHand = false),
            nowMs = 40_000L,
            languageCode = "en"
        )
        assertNotNull(cueLeftPref)
        assertEquals(LiveFormCueType.DRIBBLE_WEAK_HAND, cueLeftPref!!.cueType)
        assertTrue(cueLeftPref.spokenText.contains("right", ignoreCase = true))

        // Advanced Move: Euro Step narrow gather triggers MOVE_EURO_GATHER
        val euroCue = coordinator.evaluate(
            VisionLiveState(
                mode = VisionMode.ADVANCED_MOVE,
                personDetected = true,
                advancedMove = com.example.core.ai.AdvancedMoveTelemetry(
                    activeMoveId = "euro_step",
                    activeMoveName = "Euro Step",
                    stanceRatio = 0.92f
                )
            ),
            nowMs = 55_000L,
            languageCode = "fr"
        )
        assertNotNull(euroCue)
        assertEquals(LiveFormCueType.MOVE_EURO_GATHER, euroCue!!.cueType)
        assertTrue(euroCue.spokenText.isNotBlank())
    }
}
