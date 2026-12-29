package com.example.core.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute {
    @Serializable data object HomeDashboard : AppRoute
    @Serializable data object TrainingDashboard : AppRoute
    @Serializable data class AiCamera(
        val mode: String = "SHOOTING",
        val focusMove: String = "Jump Shot",
        val challengeId: String = ""
    ) : AppRoute
    @Serializable data class FrameScrubber(
        val sessionId: String = ""
    ) : AppRoute
    @Serializable data object ShootingAnalysis : AppRoute
    @Serializable data object ShootingCoach : AppRoute
    @Serializable data class SkillCoach(
        val mode: String = "DRIBBLING",
        val initialFocus: String = "Crossover"
    ) : AppRoute
    @Serializable data object DribblingAnalysis : AppRoute
    @Serializable data object AdvancedMoves : AppRoute
    @Serializable data object AiCoach : AppRoute
    @Serializable data object TrainingPrograms : AppRoute
    @Serializable data class PersonalTrain(
        val inspiredBy: String = "",
        val focusCsv: String = "",
        val trainMode: String = "Solo"
    ) : AppRoute
    @Serializable data object ElitePlayers : AppRoute
    @Serializable data object Statistics : AppRoute
    @Serializable data object CompeteHub : AppRoute
    @Serializable data object Friends : AppRoute
    @Serializable data object Teams : AppRoute
    @Serializable data object Challenges : AppRoute
    @Serializable data class HeadToHeadArena(val challengeId: String) : AppRoute
    @Serializable data object Leaderboards : AppRoute
    @Serializable data object PlayerProfile : AppRoute
    @Serializable data object Settings : AppRoute
}
