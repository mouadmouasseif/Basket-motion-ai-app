package com.example.core.database

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.common.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "basketmotion_prefs")

data class UserSettingsState(
    val onboardingCompleted: Boolean = false,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val showSkeletonOverlay: Boolean = true,
    val showAngleMetrics: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val audioCueEnabled: Boolean = true,
    val voiceCoachEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val workoutReminderEnabled: Boolean = false,
    val workoutReminderHour: Int = 18,
    val workoutReminderMinute: Int = 0,
    val restTimerSeconds: Int = 60,
    val publicProfile: Boolean = true,
    val offlineTrainingMode: Boolean = false,
    val offlineGuestActive: Boolean = false,
    val cachedProfile: com.example.domain.model.PlayerProfile? = null,
    val activeWeeklyPlan: ActiveWeeklyPlan? = null
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val LANGUAGE = stringPreferencesKey("language_code")
        val SKELETON_OVERLAY = booleanPreferencesKey("skeleton_overlay")
        val ANGLE_METRICS = booleanPreferencesKey("angle_metrics")
        val HAPTICS = booleanPreferencesKey("haptic_feedback")
        val AUDIO_CUES = booleanPreferencesKey("audio_cue_enabled")
        val VOICE_COACH = booleanPreferencesKey("voice_coach_enabled")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val WORKOUT_REMINDER_ENABLED = booleanPreferencesKey("workout_reminder_enabled")
        val WORKOUT_REMINDER_HOUR = intPreferencesKey("workout_reminder_hour")
        val WORKOUT_REMINDER_MINUTE = intPreferencesKey("workout_reminder_minute")
        val REST_TIMER_SECONDS = intPreferencesKey("rest_timer_seconds")
        val PUBLIC_PROFILE = booleanPreferencesKey("public_profile")
        val OFFLINE_TRAINING_MODE = booleanPreferencesKey("offline_training_mode")
        val OFFLINE_GUEST_ACTIVE = booleanPreferencesKey("offline_guest_active")
        val CACHED_PROFILE_JSON = stringPreferencesKey("cached_profile_json")
        val ACTIVE_WEEKLY_PLAN_JSON = stringPreferencesKey("active_weekly_plan_json")
    }

    val settingsFlow: Flow<UserSettingsState> = context.dataStore.data.map { prefs ->
        UserSettingsState(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            showSkeletonOverlay = prefs[Keys.SKELETON_OVERLAY] ?: true,
            showAngleMetrics = prefs[Keys.ANGLE_METRICS] ?: true,
            hapticFeedbackEnabled = prefs[Keys.HAPTICS] ?: true,
            audioCueEnabled = prefs[Keys.AUDIO_CUES] ?: true,
            voiceCoachEnabled = prefs[Keys.VOICE_COACH] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true,
            workoutReminderEnabled = prefs[Keys.WORKOUT_REMINDER_ENABLED] ?: false,
            workoutReminderHour = (prefs[Keys.WORKOUT_REMINDER_HOUR] ?: 18).coerceIn(0, 23),
            workoutReminderMinute = (prefs[Keys.WORKOUT_REMINDER_MINUTE] ?: 0).coerceIn(0, 59),
            restTimerSeconds = (prefs[Keys.REST_TIMER_SECONDS] ?: 60).coerceIn(15, 300),
            publicProfile = prefs[Keys.PUBLIC_PROFILE] ?: true,
            offlineTrainingMode = prefs[Keys.OFFLINE_TRAINING_MODE] ?: false,
            offlineGuestActive = prefs[Keys.OFFLINE_GUEST_ACTIVE] ?: false,
            cachedProfile = decodeCachedProfile(prefs[Keys.CACHED_PROFILE_JSON]),
            activeWeeklyPlan = decodeActiveWeeklyPlan(prefs[Keys.ACTIVE_WEEKLY_PLAN_JSON])
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setSkeletonOverlay(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SKELETON_OVERLAY] = enabled }
    }

    suspend fun setAngleMetrics(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ANGLE_METRICS] = enabled }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setAudioCueEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUDIO_CUES] = enabled }
    }

    suspend fun setVoiceCoachEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VOICE_COACH] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS] = enabled }
    }

    suspend fun setWorkoutReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WORKOUT_REMINDER_ENABLED] = enabled }
    }

    suspend fun setWorkoutReminderTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.WORKOUT_REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.WORKOUT_REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setRestTimerSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.REST_TIMER_SECONDS] = seconds.coerceIn(15, 300) }
    }

    suspend fun setPublicProfile(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PUBLIC_PROFILE] = enabled }
    }

    suspend fun setOfflineTrainingMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.OFFLINE_TRAINING_MODE] = enabled }
    }

    suspend fun setOfflineGuestActive(active: Boolean) {
        context.dataStore.edit { it[Keys.OFFLINE_GUEST_ACTIVE] = active }
    }

    suspend fun setCachedProfile(profile: com.example.domain.model.PlayerProfile) {
        context.dataStore.edit { it[Keys.CACHED_PROFILE_JSON] = encodeCachedProfile(profile) }
    }

    suspend fun setActiveWeeklyPlan(plan: ActiveWeeklyPlan) {
        context.dataStore.edit { it[Keys.ACTIVE_WEEKLY_PLAN_JSON] = encodeActiveWeeklyPlan(plan) }
    }

    suspend fun toggleActivePlanDay(dayIndex: Int) {
        context.dataStore.edit { prefs ->
            val current = decodeActiveWeeklyPlan(prefs[Keys.ACTIVE_WEEKLY_PLAN_JSON]) ?: return@edit
            if (dayIndex !in current.days.indices) return@edit
            val updatedDays = current.days.mapIndexed { idx, day ->
                if (idx == dayIndex) day.copy(completed = !day.completed) else day
            }
            prefs[Keys.ACTIVE_WEEKLY_PLAN_JSON] = encodeActiveWeeklyPlan(current.copy(days = updatedDays))
        }
    }

    suspend fun resetActivePlanCheckoffs() {
        context.dataStore.edit { prefs ->
            val current = decodeActiveWeeklyPlan(prefs[Keys.ACTIVE_WEEKLY_PLAN_JSON]) ?: return@edit
            val resetDays = current.days.map { it.copy(completed = false) }
            prefs[Keys.ACTIVE_WEEKLY_PLAN_JSON] = encodeActiveWeeklyPlan(current.copy(days = resetDays))
        }
    }

    suspend fun clearActiveWeeklyPlan() {
        context.dataStore.edit { it.remove(Keys.ACTIVE_WEEKLY_PLAN_JSON) }
    }
}
