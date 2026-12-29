package com.example.domain.model

data class ProgramDrill(
    val id: String,
    val title: String,
    val description: String,
    val durationMinutes: Int,
    val targetReps: Int,
    val objective: String
)

data class TrainingProgram(
    val id: String,
    val title: String,
    val category: String,
    val difficulty: String,
    val durationMinutes: Int,
    val objective: String,
    val drills: List<ProgramDrill>
)

data class AdvancedMoveSpec(
    val id: String,
    val name: String,
    val category: String,
    val difficulty: String,
    val biomechanicalCue: String,
    val detectionCriteria: List<String>,
    val targetReps: Int
)

object BasketMotionCatalog {
    val positions = listOf("PG", "SG", "SF", "PF", "C")
    val skillLevels = listOf("Beginner", "Intermediate", "Advanced", "Professional")
    val dominantHands = listOf("Right", "Left", "Ambidextrous")
    val programCategories = listOf(
        "All", "Shooting", "Dribbling", "Ball Handling",
        "Footwork", "Speed", "Agility", "Vertical Jump", "Endurance", "Conditioning"
    )
    val programDifficulties = listOf("All", "Beginner", "Intermediate", "Advanced", "Professional")

    val trainingPrograms = listOf(
        TrainingProgram(
            id = "prog_shoot_foundations",
            title = "Pure Arc Foundations",
            category = "Shooting",
            difficulty = "Beginner",
            durationMinutes = 25,
            objective = "Build repeatable elbow alignment, balanced footwork, and high release follow-through.",
            drills = listOf(
                ProgramDrill("d1", "One-Hand Form Shots", "Focus on wrist snap and elbow verticality at close range.", 8, 30, "90%+ elbow alignment"),
                ProgramDrill("d2", "Balance & Load Catch", "Hop into balanced stance with 120-degree knee load before rising.", 9, 25, "Symmetric foot base"),
                ProgramDrill("d3", "Free Throw Rhythm", "Consistent pre-shot routine and 1-second follow-through hold.", 8, 20, "Smooth vertical transfer")
            )
        ),
        TrainingProgram(
            id = "prog_shoot_pro",
            title = "Perimeter Sniper Lab",
            category = "Shooting",
            difficulty = "Professional",
            durationMinutes = 35,
            objective = "High-speed catch-and-shoot separation, step-back balance, and contested release height.",
            drills = listOf(
                ProgramDrill("d4", "Relocation 3PT Rhythm", "Sprint-to-stop footwork into immediate shot pocket.", 12, 35, "Sub-0.45s load-to-release"),
                ProgramDrill("d5", "Step-Back Separation", "Hard pushback deceleration into balanced vertical rise.", 12, 20, "Zero lateral drift"),
                ProgramDrill("d6", "Fadeaway Arc Control", "Controlled 12-degree trunk lean with high wrist finish.", 11, 20, "High release point")
            )
        ),
        TrainingProgram(
            id = "prog_dribble_control",
            title = "Two-Hand Tight Handle",
            category = "Dribbling",
            difficulty = "Intermediate",
            durationMinutes = 25,
            objective = "Develop weak-hand pound speed, low center of gravity, and crisp crossover timing.",
            drills = listOf(
                ProgramDrill("d7", "Low Pound Dribble", "Keep ball below knee height with rapid wrist snap.", 8, 80, "High cadence > 110 BPM"),
                ProgramDrill("d8", "Alternating V-Cross", "Snap crossover across midline while dropping chest.", 9, 60, "Wide shoulder shift"),
                ProgramDrill("d9", "Pocket Pull-Back", "Shift pace from high hesitate to low tight pocket.", 8, 40, "Change of height")
            )
        ),
        TrainingProgram(
            id = "prog_ball_handling",
            title = "Combo Chain Mastery",
            category = "Ball Handling",
            difficulty = "Advanced",
            durationMinutes = 30,
            objective = "Chain between-the-legs, behind-the-back, and spin moves under pressure.",
            drills = listOf(
                ProgramDrill("d10", "Between-the-Legs Split", "Snap into split lunge stance and exchange cleanly.", 10, 50, "Deep hip drop"),
                ProgramDrill("d11", "Behind-the-Back Wrap", "Protect the ball behind torso plane while gliding laterally.", 10, 50, "Zero look-down"),
                ProgramDrill("d12", "Tight Spin Counter", "Seal hip and rotate 360 degrees with low dribble control.", 10, 30, "Compact shoulder rotation")
            )
        ),
        TrainingProgram(
            id = "prog_footwork_euro",
            title = "Finisher Footwork & Euro",
            category = "Footwork",
            difficulty = "Intermediate",
            durationMinutes = 25,
            objective = "Sharpen deceleration, euro step lateral stride, and balanced gather angles.",
            drills = listOf(
                ProgramDrill("d13", "Euro Step Gather", "Wide lateral step-1 into opposite-foot explosive finish.", 12, 24, "Wide lateral displacement"),
                ProgramDrill("d14", "Jump-Stop Pivots", "Land two-foot strong and execute reverse/forward pivots.", 13, 30, "Zero travel drift")
            )
        ),
        TrainingProgram(
            id = "prog_speed_firststep",
            title = "Explosive First Step",
            category = "Speed",
            difficulty = "Advanced",
            durationMinutes = 25,
            objective = "Maximize triple-threat burst and downhill acceleration mechanics.",
            drills = listOf(
                ProgramDrill("d15", "Split-Stance Burst", "Low shin angle drive out of triple-threat.", 12, 20, "Forward torso lean"),
                ProgramDrill("d16", "Closeout Sprint Recover", "Sprint 4m then chop feet into defensive slide.", 13, 20, "Rapid deceleration")
            )
        ),
        TrainingProgram(
            id = "prog_agility_lateral",
            title = "Defensive Lateral Agility",
            category = "Agility",
            difficulty = "Intermediate",
            durationMinutes = 20,
            objective = "Maintain low hip height during rapid change-of-direction slides.",
            drills = listOf(
                ProgramDrill("d17", "Mirror Lane Slides", "Keep hips level and hands active without crossing feet.", 10, 30, "Consistent knee bend"),
                ProgramDrill("d18", "Zig-Zag Change of Pace", "Sharp hip turn on every cone angle.", 10, 20, "Low center of mass")
            )
        ),
        TrainingProgram(
            id = "prog_vertical_bounce",
            title = "Vertical Rim Impulse",
            category = "Vertical Jump",
            difficulty = "Advanced",
            durationMinutes = 30,
            objective = "Improve countermovement jump mechanics, arm swing timing, and soft landings.",
            drills = listOf(
                ProgramDrill("d19", "Pogo Ankle Hops", "Stiff ankle rebound off balls of feet.", 10, 40, "Minimal ground contact"),
                ProgramDrill("d20", "Depth-Load Jump Reach", "Quick hip hinge into full triple-extension reach.", 20, 24, "Symmetric knee landing")
            )
        ),
        TrainingProgram(
            id = "prog_endurance_4q",
            title = "Fourth Quarter Engine",
            category = "Endurance",
            difficulty = "Professional",
            durationMinutes = 35,
            objective = "Sustain shooting form quality under elevated heart rate and fatigue.",
            drills = listOf(
                ProgramDrill("d21", "17s Line Conditioning", "Sideline-to-sideline intervals at game pace.", 15, 17, "Consistent split times"),
                ProgramDrill("d22", "Fatigue Free Throws", "Shoot immediately after sprint intervals.", 20, 30, "Score >= 85 under fatigue")
            )
        ),
        TrainingProgram(
            id = "prog_conditioning_core",
            title = "Court Core & Conditioning",
            category = "Conditioning",
            difficulty = "Beginner",
            durationMinutes = 20,
            objective = "Build anti-rotation core stability and aerobic court base.",
            drills = listOf(
                ProgramDrill("d23", "Athletic Stance Holds", "Hold balanced defensive/triple-threat posture.", 10, 12, "Neutral spine alignment"),
                ProgramDrill("d24", "Shadow Court Intervals", "Continuous footwork + imaginary closeouts.", 10, 20, "Steady cadence")
            )
        )
    )

    val advancedMoves = listOf(
        AdvancedMoveSpec(
            id = "crossover",
            name = "Crossover",
            category = "Ball Handling",
            difficulty = "Beginner",
            biomechanicalCue = "Drop chest angle while snapping wrist laterally across body midline.",
            detectionCriteria = listOf("Wrist crosses hip-shoulder midline", "Lateral shoulder shift > 8%", "Controlled low-to-mid knee flexion"),
            targetReps = 20
        ),
        AdvancedMoveSpec(
            id = "between_the_legs",
            name = "Between-the-Legs",
            category = "Ball Handling",
            difficulty = "Intermediate",
            biomechanicalCue = "Split into a wide athletic lunge and exchange the dribble beneath hip height.",
            detectionCriteria = listOf("Ankle split width > 1.35x shoulder width", "Wrist exchange below hip Y-plane", "Upright torso balance"),
            targetReps = 18
        ),
        AdvancedMoveSpec(
            id = "behind_the_back",
            name = "Behind-the-Back",
            category = "Ball Handling",
            difficulty = "Intermediate",
            biomechanicalCue = "Wrap wrist behind hip line while rotating hips cleanly to shield the ball.",
            detectionCriteria = listOf("Wrist passes near hip-glute plane", "Cross-body lateral transfer", "Head remains upright"),
            targetReps = 18
        ),
        AdvancedMoveSpec(
            id = "spin_move",
            name = "Spin Move",
            category = "Attack",
            difficulty = "Advanced",
            biomechanicalCue = "Seal defender with inside hip and execute a tight 360° shoulder reversal.",
            detectionCriteria = listOf("Shoulder span compression during 90° pivot", "Left/right shoulder X-inversion", "Balanced exit stance"),
            targetReps = 12
        ),
        AdvancedMoveSpec(
            id = "euro_step",
            name = "Euro Step",
            category = "Finishing",
            difficulty = "Advanced",
            biomechanicalCue = "Plant hard laterally on step 1, then shift shoulders opposite into upward gather.",
            detectionCriteria = listOf("Wide lateral ankle-hip displacement", "Alternating knee drive", "Upward shooting wrist gather"),
            targetReps = 12
        ),
        AdvancedMoveSpec(
            id = "step_back",
            name = "Step-Back",
            category = "Separation",
            difficulty = "Advanced",
            biomechanicalCue = "Push backward off lead foot into a wide, balanced shooting base before rising.",
            detectionCriteria = listOf("Rapid hip-width base expansion", "110°-140° knee load", "High wrist release"),
            targetReps = 15
        ),
        AdvancedMoveSpec(
            id = "fadeaway",
            name = "Fadeaway",
            category = "Shooting",
            difficulty = "Professional",
            biomechanicalCue = "Create separation with controlled backward torso lean and high-arc follow-through.",
            detectionCriteria = listOf("Backward shoulder-hip lean 8°-22°", "Elevated release above eye line", "Full elbow extension > 155°"),
            targetReps = 12
        ),
        AdvancedMoveSpec(
            id = "layup",
            name = "Layup",
            category = "Finishing",
            difficulty = "Beginner",
            biomechanicalCue = "Drive inside knee upward synchronously with high soft-touch finishing hand.",
            detectionCriteria = listOf("Asymmetric knee lift", "Single-arm high vertical extension", "Balanced landing"),
            targetReps = 15
        ),
        AdvancedMoveSpec(
            id = "jump_shot",
            name = "Jump Shot",
            category = "Shooting",
            difficulty = "Beginner",
            biomechanicalCue = "Load knees symmetrically, align elbow under wrist, and hold follow-through.",
            detectionCriteria = listOf("Knee load 110°-145°", "Elbow tucked ~85°-105° on load", "Release extension > 155°"),
            targetReps = 20
        )
    )
}
