package com.example

import com.example.core.database.LocalExerciseProgressEntity
import com.example.core.database.LocalTrainingSessionEntity
import com.example.core.database.OFFLINE_LOCAL_USER_ID
import com.example.core.database.decodeCachedProfile
import com.example.core.database.defaultOfflineGuestProfile
import com.example.core.database.encodeCachedProfile
import com.example.core.database.toExerciseHistory
import com.example.core.database.toTrainingSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OfflineModeHelperTest {

    @Test
    fun cachedProfile_roundTripsJsonCleanly() {
        val original = defaultOfflineGuestProfile().copy(
            displayName = "Mouad",
            position = "SG",
            skillLevel = "Advanced",
            shootingRating = 86L,
            dribblingRating = 84L,
            overallRating = 85L,
            totalSessions = 12L
        )
        val decoded = decodeCachedProfile(encodeCachedProfile(original))
        assertNotNull(decoded)
        decoded!!
        assertEquals("Mouad", decoded.displayName)
        assertEquals("SG", decoded.position)
        assertEquals("Advanced", decoded.skillLevel)
        assertEquals(86L, decoded.shootingRating)
        assertEquals(84L, decoded.dribblingRating)
        assertEquals(85L, decoded.overallRating)
        assertEquals(12L, decoded.totalSessions)
    }

    @Test
    fun decodeCachedProfile_returnsNullOnInvalidOrBlank() {
        assertNull(decodeCachedProfile(null))
        assertNull(decodeCachedProfile("   "))
        assertNull(decodeCachedProfile("{bad-json"))
    }

    @Test
    fun localEntities_mapToDomainModelsWithOfflineMarker() {
        val sessionEntity = LocalTrainingSessionEntity(
            id = "sess_offline_1",
            userId = OFFLINE_LOCAL_USER_ID,
            moduleType = "SHOOTING",
            moveName = "Jump Shot",
            durationSeconds = 300,
            repetitions = 40,
            overallScore = 88,
            balanceScore = 90,
            kneeScore = 84,
            elbowScore = 87,
            releaseScore = 89,
            followThroughScore = 91,
            feedbackSummary = "Clean arc and balance.",
            createdAtMillis = 1700000000000L,
            syncedToCloud = false
        )
        val domainSession = sessionEntity.toTrainingSession()
        assertEquals("sess_offline_1", domainSession.id)
        assertEquals("SHOOTING", domainSession.moduleType)
        assertEquals(40L, domainSession.repetitions)
        assertEquals(88L, domainSession.overallScore)
        assertEquals("offline-pending", domainSession.modelVersion)

        val syncedSession = sessionEntity.copy(syncedToCloud = true).toTrainingSession()
        assertEquals("mlkit-pose-18.0", syncedSession.modelVersion)

        val drillEntity = LocalExerciseProgressEntity(
            drillKey = "offline_prog1_form",
            userId = OFFLINE_LOCAL_USER_ID,
            programId = "prog1",
            drillTitle = "Form Shots",
            completedCount = 1,
            lastCompletedMillis = 1700000000000L
        )
        val domainDrill = drillEntity.toExerciseHistory()
        assertEquals("prog1", domainDrill.programId)
        assertEquals("Form Shots", domainDrill.drillTitle)
    }
}
