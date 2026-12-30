package com.example.core.ai

enum class LiveFormCueType(val key: String) {
    // Shooting cues
    ELBOW_TUCK("elbow_tuck"),
    KNEE_LOAD("knee_load"),
    TORSO_BALANCE("torso_balance"),
    RELEASE_EXTENSION("release_extension"),
    FOLLOW_THROUGH_SNAP("follow_through_snap"),
    FORM_LOCKED("form_locked"),

    // Dribbling cues
    DRIBBLE_WEAK_HAND("dribble_weak_hand"),
    DRIBBLE_TOO_HIGH("dribble_too_high"),
    DRIBBLE_PUSH_PACE("dribble_push_pace"),
    DRIBBLE_CLEAN_CROSS("dribble_clean_cross"),

    // 9 Advanced Moves cues
    MOVE_EURO_GATHER("move_euro_gather"),
    MOVE_STEP_BACK_BASE("move_step_back_base"),
    MOVE_FADEAWAY_BALANCE("move_fadeaway_balance"),
    MOVE_SPIN_SEAL("move_spin_seal"),
    MOVE_LAYUP_KNEE("move_layup_knee"),
    MOVE_CLEAN_REP("move_clean_rep")
}

data class SelectedVoiceCue(
    val cueType: LiveFormCueType,
    val cueKey: String,
    val spokenText: String,
    val priority: Int
)

/**
 * Pure Kotlin state machine that inspects live ML Kit pose telemetry across Shooting,
 * Dribbling, and 9 Advanced Moves and selects concise, rate-limited coaching adjustments
 * for Firebase AI TTS synthesis — respecting dominant Left/Right hand calibration.
 */
class LiveVoiceCueCoordinator(
    private val minGlobalCooldownMs: Long = 7_500L,
    private val postShotCooldownMs: Long = 4_500L,
    private val sameCueRepeatCooldownMs: Long = 15_000L
) {
    private var lastAnyCueMs: Long = -1L
    private var lastEvaluatedShotsCount: Int = 0
    private var lastEvaluatedDribbleReps: Int = 0
    private var lastEvaluatedCrossovers: Int = 0
    private var lastEvaluatedMoveReps: Int = 0
    private val lastCueTimestamps = mutableMapOf<LiveFormCueType, Long>()

    fun reset() {
        lastAnyCueMs = -1L
        lastEvaluatedShotsCount = 0
        lastEvaluatedDribbleReps = 0
        lastEvaluatedCrossovers = 0
        lastEvaluatedMoveReps = 0
        lastCueTimestamps.clear()
    }

    fun evaluate(
        state: VisionLiveState,
        nowMs: Long,
        languageCode: String
    ): SelectedVoiceCue? {
        if (!state.personDetected) return null

        val result: Triple<LiveFormCueType, Int, Boolean>? = when (state.mode) {
            VisionMode.SHOOTING -> evaluateShooting(state.shooting)
            VisionMode.DRIBBLING -> evaluateDribbling(state.dribbling)
            VisionMode.ADVANCED_MOVE -> evaluateAdvancedMove(state.advancedMove, state.dribbling)
        }

        val (cueType, priority, isMilestoneEvent) = result ?: return null

        val requiredGap = if (isMilestoneEvent) postShotCooldownMs else minGlobalCooldownMs
        if (lastAnyCueMs >= 0L && (nowMs - lastAnyCueMs) < requiredGap) {
            return null
        }

        val lastSameCue = lastCueTimestamps[cueType]
        if (lastSameCue != null && (nowMs - lastSameCue) < sameCueRepeatCooldownMs) {
            return null
        }

        lastAnyCueMs = nowMs
        lastCueTimestamps[cueType] = nowMs

        val cacheKey = "${cueType.key}_${if (state.preferRightHand) "r" else "l"}"
        return SelectedVoiceCue(
            cueType = cueType,
            cueKey = cacheKey,
            spokenText = localizedVoiceCueText(cueType, languageCode, state.preferRightHand),
            priority = priority
        )
    }

    private fun evaluateShooting(shooting: ShootingTelemetry): Triple<LiveFormCueType, Int, Boolean>? {
        val shotJustCompleted = shooting.shotsDetected > lastEvaluatedShotsCount
        if (shotJustCompleted) {
            lastEvaluatedShotsCount = shooting.shotsDetected
            val (type, prio) = evaluatePostShotAdjustment(shooting)
            return Triple(type, prio, true)
        }
        val live = evaluateLivePhaseAdjustment(shooting) ?: return null
        return Triple(live.first, live.second, false)
    }

    private fun evaluateDribbling(dribbling: DribblingTelemetry): Triple<LiveFormCueType, Int, Boolean>? {
        val crossoverCompleted = dribbling.crossoverReps > lastEvaluatedCrossovers
        if (crossoverCompleted) {
            lastEvaluatedCrossovers = dribbling.crossoverReps
            lastEvaluatedDribbleReps = dribbling.totalReps
            return Triple(LiveFormCueType.DRIBBLE_CLEAN_CROSS, 2, true)
        }

        val repUpdated = dribbling.totalReps > lastEvaluatedDribbleReps
        if (repUpdated) {
            lastEvaluatedDribbleReps = dribbling.totalReps
        }

        if (dribbling.totalReps >= 4) {
            if (dribbling.weakHandReps == 0 || dribbling.weakHandReps * 3 < dribbling.dominantHandReps) {
                return Triple(LiveFormCueType.DRIBBLE_WEAK_HAND, 3, repUpdated)
            }
            if (dribbling.dribbleHeightRatio in 0.01f..0.34f) {
                return Triple(LiveFormCueType.DRIBBLE_TOO_HIGH, 3, repUpdated)
            }
            if (dribbling.dribblesPerMinute in 1..84) {
                return Triple(LiveFormCueType.DRIBBLE_PUSH_PACE, 2, repUpdated)
            }
        }
        return null
    }

    private fun evaluateAdvancedMove(
        move: AdvancedMoveTelemetry,
        dribbling: DribblingTelemetry
    ): Triple<LiveFormCueType, Int, Boolean>? {
        val moveJustCompleted = move.repsCompleted > lastEvaluatedMoveReps
        if (moveJustCompleted) {
            lastEvaluatedMoveReps = move.repsCompleted
            if (move.lastExecutionScore in 1..79) {
                val specific = when (move.activeMoveId) {
                    "euro_step" -> LiveFormCueType.MOVE_EURO_GATHER
                    "step_back" -> LiveFormCueType.MOVE_STEP_BACK_BASE
                    "fadeaway" -> LiveFormCueType.MOVE_FADEAWAY_BALANCE
                    "spin_move" -> LiveFormCueType.MOVE_SPIN_SEAL
                    "layup" -> LiveFormCueType.MOVE_LAYUP_KNEE
                    else -> LiveFormCueType.DRIBBLE_CLEAN_CROSS
                }
                return Triple(specific, 3, true)
            }
            return Triple(LiveFormCueType.MOVE_CLEAN_REP, 1, true)
        }

        return when (move.activeMoveId) {
            "euro_step" -> if (move.stanceRatio < 1.15f) Triple(LiveFormCueType.MOVE_EURO_GATHER, 2, false) else null
            "step_back" -> if (move.stanceRatio < 1.12f) Triple(LiveFormCueType.MOVE_STEP_BACK_BASE, 2, false) else null
            "fadeaway" -> if (move.torsoTiltDeg > 25f) Triple(LiveFormCueType.MOVE_FADEAWAY_BALANCE, 3, false) else null
            "spin_move" -> if (move.stanceRatio < 1.0f) Triple(LiveFormCueType.MOVE_SPIN_SEAL, 2, false) else null
            "layup" -> if (move.torsoTiltDeg > 20f) Triple(LiveFormCueType.MOVE_LAYUP_KNEE, 2, false) else null
            "crossover", "between_the_legs", "behind_the_back" -> evaluateDribbling(dribbling)
            else -> null
        }
    }

    private fun evaluatePostShotAdjustment(shooting: ShootingTelemetry): Pair<LiveFormCueType, Int> {
        val deficits = buildList {
            if (shooting.elbowScore in 1..78) add(Triple(LiveFormCueType.ELBOW_TUCK, 78 - shooting.elbowScore, 3))
            if (shooting.releaseScore in 1..79) add(Triple(LiveFormCueType.RELEASE_EXTENSION, 79 - shooting.releaseScore, 3))
            if (shooting.followThroughScore in 1..78) add(Triple(LiveFormCueType.FOLLOW_THROUGH_SNAP, 78 - shooting.followThroughScore, 2))
            if (shooting.kneeScore in 1..76) add(Triple(LiveFormCueType.KNEE_LOAD, 76 - shooting.kneeScore, 2))
            if (shooting.balanceScore in 1..76) add(Triple(LiveFormCueType.TORSO_BALANCE, 76 - shooting.balanceScore, 2))
        }
        val worst = deficits.maxByOrNull { it.second }
        if (worst != null) {
            return worst.first to worst.third
        }
        return LiveFormCueType.FORM_LOCKED to 1
    }

    private fun evaluateLivePhaseAdjustment(shooting: ShootingTelemetry): Pair<LiveFormCueType, Int>? {
        val inPocketOrLoad = shooting.phase == ShootingPhase.PREPARATION ||
            shooting.phase == ShootingPhase.LOADING
        if (!inPocketOrLoad) return null

        if (shooting.torsoTiltDeg > 15f) {
            return LiveFormCueType.TORSO_BALANCE to 2
        }
        if (shooting.elbowAngleDeg > 0f && (shooting.elbowAngleDeg < 70f || shooting.elbowAngleDeg in 118f..142f)) {
            return LiveFormCueType.ELBOW_TUCK to 3
        }
        if (shooting.phase == ShootingPhase.LOADING && shooting.kneeAngleDeg > 154f) {
            return LiveFormCueType.KNEE_LOAD to 2
        }
        return null
    }
}

fun localizedVoiceCueText(
    cueType: LiveFormCueType,
    languageCode: String,
    preferRightHand: Boolean = true
): String {
    return when (languageCode.lowercase().take(2)) {
        "fr" -> when (cueType) {
            LiveFormCueType.ELBOW_TUCK -> "Garde le coude bien rentré !"
            LiveFormCueType.KNEE_LOAD -> "Fléchis davantage les genoux avant de monter !"
            LiveFormCueType.TORSO_BALANCE -> "Garde les épaules droites et équilibrées !"
            LiveFormCueType.RELEASE_EXTENSION -> "Allonge bien le coude vers le haut au lâcher !"
            LiveFormCueType.FOLLOW_THROUGH_SNAP -> "Maintiens le fouetté du poignet plus longtemps !"
            LiveFormCueType.FORM_LOCKED -> "Beau geste ! Garde ce rythme."
            LiveFormCueType.DRIBBLE_WEAK_HAND -> if (preferRightHand) {
                "Travaille ta main gauche, garde le ballon bas !"
            } else {
                "Travaille ta main droite, garde le ballon bas !"
            }
            LiveFormCueType.DRIBBLE_TOO_HIGH -> "Dribble trop haut ! Pousse le ballon sous la hanche."
            LiveFormCueType.DRIBBLE_PUSH_PACE -> "Accélère la cadence et garde les genoux fléchis !"
            LiveFormCueType.DRIBBLE_CLEAN_CROSS -> "Beau crossover ! Enchaîne sur tes appuis."
            LiveFormCueType.MOVE_EURO_GATHER -> "Allonge le premier pas et protège le ballon à deux mains !"
            LiveFormCueType.MOVE_STEP_BACK_BASE -> "Élargis ta base au step-back pour bien te stabiliser !"
            LiveFormCueType.MOVE_FADEAWAY_BALANCE -> "Contrôle l'inclinaison du buste en fadeaway !"
            LiveFormCueType.MOVE_SPIN_SEAL -> "Protège avec l'épaule et tourne rapidement !"
            LiveFormCueType.MOVE_LAYUP_KNEE -> "Monte le genou fort vers le cercle sur ton double pas !"
            LiveFormCueType.MOVE_CLEAN_REP -> "Mouvement propre ! Recommence avec la même explosivité."
        }
        "ar" -> when (cueType) {
            LiveFormCueType.ELBOW_TUCK -> "أبقِ مرفقك مضموماً للداخل!"
            LiveFormCueType.KNEE_LOAD -> "اثنِ ركبتيك أكثر قبل القفز!"
            LiveFormCueType.TORSO_BALANCE -> "حافظ على استقامة كتفيك وتوازنك!"
            LiveFormCueType.RELEASE_EXTENSION -> "مدّ مرفقك عالياً عند لحظة الإطلاق!"
            LiveFormCueType.FOLLOW_THROUGH_SNAP -> "ثبّت حركة المعصم لوقت أطول!"
            LiveFormCueType.FORM_LOCKED -> "تصويب متقن! حافظ على هذا الإيقاع."
            LiveFormCueType.DRIBBLE_WEAK_HAND -> if (preferRightHand) {
                "درّب يدك اليسرى الأضعف وأبقِ الكرة منخفضة!"
            } else {
                "درّب يدك اليمنى الأضعف وأبقِ الكرة منخفضة!"
            }
            LiveFormCueType.DRIBBLE_TOO_HIGH -> "التنطيط مرتفع! اضغط الكرة أسفل مستوى الورك."
            LiveFormCueType.DRIBBLE_PUSH_PACE -> "ارفع إيقاع التنطيط وحافظ على ثني الركبتين!"
            LiveFormCueType.DRIBBLE_CLEAN_CROSS -> "كروس أوفر ممتاز! حافظ على توازنك."
            LiveFormCueType.MOVE_EURO_GATHER -> "وسّع خطوة اليورو ستيب وثبّت الكرة عند الجمع!"
            LiveFormCueType.MOVE_STEP_BACK_BASE -> "وسّع قاعدة قدميك في الستيب باك لتثبيت التصويب!"
            LiveFormCueType.MOVE_FADEAWAY_BALANCE -> "اضبط ميلان الجذع في الفيدأواي ولا تفرط بالانحناء!"
            LiveFormCueType.MOVE_SPIN_SEAL -> "اقفل بالكتف ولفّ بسرعة مع حماية الكرة!"
            LiveFormCueType.MOVE_LAYUP_KNEE -> "ارفع ركبتك بقوة نحو السلة عند الختام!"
            LiveFormCueType.MOVE_CLEAN_REP -> "أداء رائع! كرر الحركة بنفس الانفجار."
        }
        else -> when (cueType) {
            LiveFormCueType.ELBOW_TUCK -> "Keep your elbow tucked!"
            LiveFormCueType.KNEE_LOAD -> "Bend your knees deeper before rising!"
            LiveFormCueType.TORSO_BALANCE -> "Square your shoulders and stay balanced!"
            LiveFormCueType.RELEASE_EXTENSION -> "Extend your elbow high on release!"
            LiveFormCueType.FOLLOW_THROUGH_SNAP -> "Hold your gooseneck wrist snap longer!"
            LiveFormCueType.FORM_LOCKED -> "Clean form! Keep that rhythm."
            LiveFormCueType.DRIBBLE_WEAK_HAND -> if (preferRightHand) {
                "Work your weak left hand and keep the pound low!"
            } else {
                "Work your weak right hand and keep the pound low!"
            }
            LiveFormCueType.DRIBBLE_TOO_HIGH -> "Dribble is too high! Pound below your hip."
            LiveFormCueType.DRIBBLE_PUSH_PACE -> "Push your dribble tempo faster and stay low!"
            LiveFormCueType.DRIBBLE_CLEAN_CROSS -> "Crisp crossover! Stay balanced out of the break."
            LiveFormCueType.MOVE_EURO_GATHER -> "Widen your Euro Step stride and gather strong!"
            LiveFormCueType.MOVE_STEP_BACK_BASE -> "Stick a wide Step-Back base before rising to shoot!"
            LiveFormCueType.MOVE_FADEAWAY_BALANCE -> "Control your Fadeaway lean and square your shoulders!"
            LiveFormCueType.MOVE_SPIN_SEAL -> "Seal with your inside shoulder on the Spin Move!"
            LiveFormCueType.MOVE_LAYUP_KNEE -> "Drive your inside knee high toward the rim!"
            LiveFormCueType.MOVE_CLEAN_REP -> "Sharp execution! Attack the next rep with pace."
        }
    }
}
