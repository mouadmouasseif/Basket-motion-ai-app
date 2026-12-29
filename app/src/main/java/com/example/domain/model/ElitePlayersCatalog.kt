package com.example.domain.model

enum class SeasonPhase {
    OFF_SEASON,
    IN_SEASON
}

enum class PlayerEra {
    CURRENT_STAR,
    LEGEND
}

data class EliteDayPlan(
    val day: String,
    val focus: String,
    val durationMinutes: Int,
    val intensity: String,
    val drills: List<String>,
    val visionMode: String = "SHOOTING"
)

data class EliteStatLine(
    val ppg: String,
    val apg: String,
    val rpg: String,
    val fgPct: String,
    val threePtPct: String,
    val referenceLabel: String
)

data class ElitePlayerProfile(
    val id: String,
    val name: String,
    val team: String,
    val position: String,
    val archetype: String,
    val bioSummary: String,
    val defaultFocusImprovements: List<String>,
    val recommendedTrainMode: String,
    val stats: EliteStatLine,
    val offSeasonPlan: List<EliteDayPlan>,
    val inSeasonPlan: List<EliteDayPlan>,
    val era: PlayerEra = PlayerEra.CURRENT_STAR
)

object ElitePlayersCatalog {

    val players: List<ElitePlayerProfile> = listOf(
        ElitePlayerProfile(
            id = "stephen_curry",
            name = "Stephen Curry",
            team = "Golden State Warriors",
            position = "PG",
            archetype = "Off-Ball Shooting & Range",
            bioSummary = "Endless relocation endurance, rapid one-motion release off screens, and elite two-ball handling under fatigue.",
            defaultFocusImprovements = listOf("Shooting", "Conditioning", "Dribbling"),
            recommendedTrainMode = "Solo",
            stats = EliteStatLine(
                ppg = "24.7",
                apg = "6.4",
                rpg = "4.7",
                fgPct = "47.2%",
                threePtPct = "42.4%",
                referenceLabel = "Career NBA Benchmark"
            ),
            offSeasonPlan = listOf(
                EliteDayPlan(
                    day = "Mon",
                    focus = "Deep Shooting Mechanics & Form",
                    durationMinutes = 90,
                    intensity = "High",
                    drills = listOf(
                        "100 form shots inside 12 ft focusing on one-motion flow",
                        "5-spot relocation 3PT series (make 10 per spot)",
                        "Two-ball low pound into pull-up mid-range (4 x 12)"
                    ),
                    visionMode = "SHOOTING"
                ),
                EliteDayPlan(
                    day = "Tue",
                    focus = "Lower-Body Power & Core Stability",
                    durationMinutes = 75,
                    intensity = "High",
                    drills = listOf(
                        "Trap-bar deadlift 4 x 5 for explosive base",
                        "Single-leg RDL & lateral deceleration hops (3 x 8/leg)",
                        "Anti-rotation Pallof press & plank circuit (3 rounds)"
                    ),
                    visionMode = "ADVANCED_MOVE"
                ),
                EliteDayPlan(
                    day = "Wed",
                    focus = "Two-Ball Handles & Off-Screen Footwork",
                    durationMinutes = 80,
                    intensity = "Very High",
                    drills = listOf(
                        "Tennis ball toss + low crossover combos (5 x 60s)",
                        "Curl / flare / fade screen reads into catch-and-shoot (60 makes)",
                        "15-minute tempo conditioning sprints"
                    ),
                    visionMode = "DRIBBLING"
                ),
                EliteDayPlan(
                    day = "Thu",
                    focus = "Active Recovery & Shooting Touch",
                    durationMinutes = 45,
                    intensity = "Low",
                    drills = listOf(
                        "Hip mobility, ankle dorsiflexion & thoracic rotation",
                        "100 swish-only free throws (fatigue reset)",
                        "Floaters & high-glass scoop finishes (40 reps)"
                    ),
                    visionMode = "SHOOTING"
                ),
                EliteDayPlan(
                    day = "Fri",
                    focus = "Game-Speed Off-Dribble Shooting",
                    durationMinutes = 90,
                    intensity = "Very High",
                    drills = listOf(
                        "Side-step and step-back 3PT series (50 makes)",
                        "Full-court sprint into transition pull-up 3 (10 sets)",
                        "Beat-the-buzzer pressure series (1 min: 10+ makes)"
                    ),
                    visionMode = "SHOOTING"
                ),
                EliteDayPlan(
                    day = "Sat",
                    focus = "Live 5v5 Relocation & Decision Speed",
                    durationMinutes = 75,
                    intensity = "High",
                    drills = listOf(
                        "Give-and-go relocate scrimmage emphasis",
                        "Two-dribble max pull-up live 1v1 reps",
                        "Film review & cooldown stretch"
                    ),
                    visionMode = "ADVANCED_MOVE"
                )
            ),
            inSeasonPlan = listOf(
                EliteDayPlan(
                    day = "Mon",
                    focus = "Game-Day Shootaround Calibration",
                    durationMinutes = 35,
                    intensity = "Low",
                    drills = listOf(
                        "25 close-range rhythm form shots",
                        "5-spot catch-and-shoot 3PT (make 5 per spot)",
                        "10 free throws & ankle band activation"
                    ),
                    visionMode = "SHOOTING"
                ),
                EliteDayPlan(
                    day = "Tue",
                    focus = "Recovery, Mobility & Handle Maintenance",
                    durationMinutes = 45,
                    intensity = "Low-Med",
                    drills = listOf(
                        "Soft tissue release & hip flexor mobility (15 min)",
                        "Stationary tight-space ball handling (10 min)",
                        "50 light spot-up corner 3s"
                    ),
                    visionMode = "DRIBBLING"
                ),
                EliteDayPlan(
                    day = "Wed",
                    focus = "Film & Quick-Release Reps",
                    durationMinutes = 50,
                    intensity = "Medium",
                    drills = listOf(
                        "Scout video breakdown of opponent drop coverage",
                        "Pindown and handoff shooting reps (40 makes)",
                        "Core stability & light isometric holds"
                    ),
                    visionMode = "SHOOTING"
                ),
                EliteDayPlan(
                    day = "Fri",
                    focus = "Micro-Load Strength & Sharpness",
                    durationMinutes = 40,
                    intensity = "Medium",
                    drills = listOf(
                        "Explosive medicine-ball rotational throws (3 x 6)",
                        "Split-squat isometric holds (3 x 25s)",
                        "Transition relocation shooting (30 makes)"
                    ),
                    visionMode = "SHOOTING"
                )
            )
        ),
        ElitePlayerProfile(
            id = "kyrie_irving",
            name = "Kyrie Irving",
            team = "Dallas Mavericks",
            position = "PG",
            archetype = "Handle Mastery & Finishing Craft",
            bioSummary = "Ambidextrous control, unpredictable rhythm changes, tight-space footwork, and high-spin English off the glass.",
            defaultFocusImprovements = listOf("Dribbling", "Finishing", "Footwork"),
            recommendedTrainMode = "Solo",
            stats = EliteStatLine(
                ppg = "23.6",
                apg = "5.6",
                rpg = "4.0",
                fgPct = "47.4%",
                threePtPct = "39.3%",
                referenceLabel = "Career NBA Benchmark"
            ),
            offSeasonPlan = listOf(
                EliteDayPlan(
                    day = "Mon",
                    focus = "Pound Dribble & Plastic-Bag Ball Control",
                    durationMinutes = 80,
                    intensity = "High",
                    drills = listOf(
                        "Hard low pounds, V-dribbles & figure-8 combos (3 x 90s)",
                        "Behind-the-back to between-legs rhythm chains (5 x 10)",
                        "Weak-hand fingertip control series (10 min)"
                    ),
                    visionMode = "DRIBBLING"
                ),
                EliteDayPlan(
                    day = "Tue",
                    focus = "Glass English & Acrobatic Finishing",
                    durationMinutes = 75,
                    intensity = "High",
                    drills = listOf(
                        "Mikan variations: reverse, outside-hand, high-glass (60 makes)",
                        "Spin-off-contact scoop finishes left & right (4 x 8)",
                        "Euro-step & pro-hop gather finishing (30 makes)"
                    ),
                    visionMode = "ADVANCED_MOVE"
                ),
                EliteDayPlan(
                    day = "Wed",
                    focus = "Ankle Mobility, Balance & Deceleration",
                    durationMinutes = 65,
                    intensity = "Medium",
                    drills = listOf(
                        "Single-leg balance catches on foam pad (3 x 30s)",
                        "Curvilinear speed cuts & stop-on-a-dime holds (4 x 6)",
                        "Core & wrist flexor endurance circuit"
                    ),
                    visionMode = "ADVANCED_MOVE"
                ),
                EliteDayPlan(
                    day = "Thu",
                    focus = "Mid-Range Footwork & Fadeaway Craft",
                    durationMinutes = 80,
                    intensity = "High",
                    drills = listOf(
                        "1-dribble pull-up off jab & rocker step (40 makes)",
                        "Post-up shoulder shimmy fadeaway (15 makes each side)",
                        "Hesitation step-back 3PT series (30 makes)"
                    ),
                    visionMode = "SHOOTING"
                ),
                EliteDayPlan(
                    day = "Fri",
                    focus = "Isolation Combos & Live Reads",
                    durationMinutes = 85,
                    intensity = "Very High",
                    drills = listOf(
                        "Triple-threat 3-dribble cap live 1v1 games",
                        "Pick-and-roll snake dribble into floater (30 reps)",
                        "Clutch free throws after sprint repeats"
                    ),
                    visionMode = "DRIBBLING"
                )
            ),
            inSeasonPlan = listOf(
                EliteDayPlan(
                    day = "Mon",
                    focus = "Handle Activation & Touch Prep",
                    durationMinutes = 35,
                    intensity = "Low",
                    drills = listOf(
                        "10-min freestyle rhythm handle warmup",
                        "Mikan high-spin glass finishes (24 makes)",
                        "15 mid-range elbow pull-ups"
                    ),
                    visionMode = "DRIBBLING"
                ),
                EliteDayPlan(
                    day = "Wed",
                    focus = "Counter Moves & Finishing Sharpness",
                    durationMinutes = 45,
                    intensity = "Medium",
                    drills = listOf(
                        "Half-speed crossover & hesitation timing reps",
                        "Both-hand floater & wrong-foot layup series (30 makes)",
                        "Hip/ankle decompression stretch"
                    ),
                    visionMode = "ADVANCED_MOVE"
                ),
                EliteDayPlan(
                    day = "Fri",
                    focus = "Mid-Range Rhythm & Recovery",
                    durationMinutes = 40,
                    intensity = "Low-Med",
                    drills = listOf(
                        "Catch-and-shoot corners + 1-dribble pull-ups (40 makes)",
                        "Light glute & hamstring isometric work",
                        "20 game-pace free throws"
                    ),
                    visionMode = "SHOOTING"
                )
            )
        ),
        ElitePlayerProfile(
            id = "ja_morant",
            name = "Ja Morant",
            team = "Memphis Grizzlies",
            position = "PG",
            archetype = "Explosive Slasher & Vertical Burst",
            bioSummary = "Elite first-step acceleration, aerial body control, change-of-pace hesitation drives, and soft paint floaters.",
            defaultFocusImprovements = listOf("Vertical Jump", "Speed & Agility", "Finishing"),
            recommendedTrainMode = "Gym / Strength",
            stats = EliteStatLine(
                ppg = "22.5",
                apg = "7.4",
                rpg = "4.7",
                fgPct = "47.1%",
                threePtPct = "31.8%",
                referenceLabel = "Career NBA Benchmark"
            ),
            offSeasonPlan = listOf(
                EliteDayPlan(
                    day = "Mon",
                    focus = "Plyometrics & First-Step Burst",
                    durationMinutes = 75,
                    intensity = "Very High",
                    drills = listOf(
                        "Depth drops to max vertical rebound touch (4 x 5)",
                        "Resisted 10-yard sled/band acceleration starts (6 x 10yd)",
                        "Pogo hops & single-leg landing stability (3 x 10)"
                    ),
                    visionMode = "ADVANCED_MOVE"
                ),
                EliteDayPlan(
                    day = "Tue",
                    focus = "Downhill Driving & Floater Touch",
                    durationMinutes = 80,
                    intensity = "High",
                    drills = listOf(
                        "In-and-out hesitation downhill finishes (40 reps)",
                        "Euro-step & stride-stop paint finishes with pad contact",
                        "Runner & high-arc floater off ball screen (40 makes)"
                    ),
                    visionMode = "ADVANCED_MOVE"
                ),
                EliteDayPlan(
                    day = "Thu",
                    focus = "Strength, Core & Safe Landing Mechanics",
                    durationMinutes = 75,
                    intensity = "High",
                    drills = listOf(
                        "Front squat or goblet explosive squat (4 x 5)",
                        "Nordic hamstring lowers & hip thrust (3 x 8)",
                        "Eccentric jump landing & deceleration drills"
                    ),
                    visionMode = "ADVANCED_MOVE"
                ),
                EliteDayPlan(
                    day = "Fri",
                    focus = "Pull-Up Jumper & Kick-Out Reads",
                    durationMinutes = 80,
                    intensity = "High",
                    drills = listOf(
                        "Pull-up mid-range off ball screen (40 makes)",
                        "Spot-up above-the-break 3PT series (50 makes)",
                        "Drive-and-kick passing accuracy under clock"
                    ),
                    visionMode = "SHOOTING"
                ),
                EliteDayPlan(
                    day = "Sat",
                    focus = "Full-Court Transition Speed & Handles",
                    durationMinutes = 65,
                    intensity = "High",
                    drills = listOf(
                        "Full-court speed-dribble change of pace (8 reps)",
                        "Spin move & behind-the-back attack counters (30 reps)",
                        "Cooldown mobility & calf/knee tendinopathy care"
                    ),
                    visionMode = "DRIBBLING"
                )
            ),
            inSeasonPlan = listOf(
                EliteDayPlan(
                    day = "Mon",
                    focus = "Tendon Prep & Explosive Primer",
                    durationMinutes = 35,
                    intensity = "Medium",
                    drills = listOf(
                        "Spanish squat isometric knee holds (3 x 35s)",
                        "3 x 3 low-volume pogo jump primers",
                        "20 paint floaters & 15 free throws"
                    ),
                    visionMode = "ADVANCED_MOVE"
                ),
                EliteDayPlan(
                    day = "Wed",
                    focus = "PnR Reads & Pull-Up Shooting",
                    durationMinutes = 45,
                    intensity = "Medium",
                    drills = listOf(
                        "Film review on weak-side tag defenders",
                        "Ball-screen pocket pass + pull-up jumper (35 reps)",
                        "Core & hip recovery work"
                    ),
                    visionMode = "SHOOTING"
                ),
                EliteDayPlan(
                    day = "Fri",
                    focus = "First-Step Sharpness & Recovery",
                    durationMinutes = 40,
                    intensity = "Low-Med",
                    drills = listOf(
                        "Short-distance jab burst into 1-dribble layup (20 reps)",
                        "Spot-up corner 3s (30 makes)",
                        "NormaTec / stretching & sleep hygiene protocol"
                    ),
                    visionMode = "ADVANCED_MOVE"
                )
            )
        ),
        ElitePlayerProfile(
            id = "lebron_james",
            name = "LeBron James",
            team = "Los Angeles Lakers",
            position = "SF/PF",
            archetype = "All-Around Power & Longevity",
            bioSummary = "World-class recovery discipline, total-body strength, high-IQ court vision, versatile post/perimeter scoring.",
            defaultFocusImprovements = listOf("Basketball IQ", "Conditioning", "Finishing"),
            recommendedTrainMode = "Team Practice",
            stats = EliteStatLine(
                ppg = "27.1",
                apg = "7.4",
                rpg = "7.5",
                fgPct = "50.6%",
                threePtPct = "34.8%",
                referenceLabel = "Career NBA Benchmark"
            ),
            offSeasonPlan = listOf(
                EliteDayPlan(
                    day = "Mon",
                    focus = "Total-Body Strength & Stability",
                    durationMinutes = 90,
                    intensity = "High",
                    drills = listOf(
                        "Upper/lower compound lifts: press, row, split squat (4 x 6)",
                        "Core stability & Pilates reformer/floor control (20 min)",
                        "Rotator cuff & hip capsule mobility block"
                    ),
                    visionMode = "ADVANCED_MOVE"
                ),
                EliteDayPlan(
                    day = "Tue",
                    focus = "Post Footwork & Perimeter Shooting",
                    durationMinutes = 80,
                    intensity = "High",
                    drills = listOf(
                        "High-post face-up jab & turnaround fadeaway (40 makes)",
                        "Trail-3 & wing catch-and-shoot series (60 makes)",
                        "Skip-pass & pocket-pass live target drills"
                    ),
                    visionMode = "SHOOTING"
                ),
                EliteDayPlan(
                    day = "Wed",
                    focus = "VersaClimber / Low-Impact Conditioning",
                    durationMinutes = 60,
                    intensity = "Very High",
                    drills = listOf(
                        "High-intensity low-impact intervals (8 x 45s hard / 45s easy)",
                        "Defensive slide agility & closeout balance (4 x 30s)",
                        "Ice/contrast recovery & soft tissue maintenance"
                    ),
                    visionMode = "ADVANCED_MOVE"
                ),
                EliteDayPlan(
                    day = "Fri",
                    focus = "Bully-Ball Finishing & Transition Vision",
                    durationMinutes = 85,
                    intensity = "High",
                    drills = listOf(
                        "Contact pad Euro-step & power two-foot finish (30 reps)",
                        "Left-block drop-step hook & counter (30 makes)",
                        "Live 3v3 read-and-react point-forward sets"
                    ),
                    visionMode = "ADVANCED_MOVE"
                ),
                EliteDayPlan(
                    day = "Sat",
                    focus = "Active Longevity & Shooting Rhythm",
                    durationMinutes = 50,
                    intensity = "Low",
                    drills = listOf(
                        "Full-body yoga & breathwork recovery (25 min)",
                        "Free-throw routine & mid-range rhythm (50 makes)",
                        "Tactical film session studying defensive coverages"
                    ),
                    visionMode = "SHOOTING"
                )
            ),
            inSeasonPlan = listOf(
                EliteDayPlan(
                    day = "Mon",
                    focus = "Longevity Core & Joint Activation",
                    durationMinutes = 45,
                    intensity = "Medium",
                    drills = listOf(
                        "Glute bridges, band walks & deep core activation",
                        "Post turnaround & free-throw touch (30 makes)",
                        "Mobility & foam-rolling maintenance"
                    ),
                    visionMode = "SHOOTING"
                ),
                EliteDayPlan(
                    day = "Wed",
                    focus = "Tactical IQ & Low-Volume Shot Work",
                    durationMinutes = 40,
                    intensity = "Low-Med",
                    drills = listOf(
                        "Detailed opponent film study (pick-and-roll coverage)",
                        "Spot-up 3PT & short-roll floater series (35 makes)",
                        "Light upper-body band maintenance"
                    ),
                    visionMode = "SHOOTING"
                ),
                EliteDayPlan(
                    day = "Fri",
                    focus = "Power Maintenance & Recovery",
                    durationMinutes = 45,
                    intensity = "Medium",
                    drills = listOf(
                        "Low-volume strength maintenance (2 x 5 controlled)",
                        "Transition outlet passes & closeout walk-throughs",
                        "Contrast recovery, hydration & sleep target (9+ hrs)"
                    ),
                    visionMode = "ADVANCED_MOVE"
                )
            )
        ),
        ElitePlayerProfile(
            id = "kevin_durant",
            name = "Kevin Durant",
            team = "Phoenix Suns",
            position = "SF/PF",
            archetype = "Unblockable Mid-Range & Pull-Up",
            bioSummary = "High-release shooting mechanics, effortless wing handle for size, lethal pin-down and elbow turnaround mastery.",
            defaultFocusImprovements = listOf("Shooting", "Footwork", "Dribbling"),
            recommendedTrainMode = "Partner",
            stats = EliteStatLine(
                ppg = "27.3",
                apg = "4.4",
                rpg = "7.0",
                fgPct = "50.1%",
                threePtPct = "38.7%",
                referenceLabel = "Career NBA Benchmark"
            ),
            offSeasonPlan = listOf(
                EliteDayPlan(
                    day = "Mon",
                    focus = "High-Release Pull-Up Mastery",
                    durationMinutes = 85,
                    intensity = "High",
                    drills = listOf(
                        "Elbow 1-dribble pull-up left & right (60 makes)",
                        "Contested high-release mid-range vs pad (40 makes)",
                        "Catch-and-shoot wing/corner 3PT (60 makes)"
                    ),
                    visionMode = "SHOOTING"
                ),
                EliteDayPlan(
                    day = "Tue",
                    focus = "Long-Strider Ball Handling",
                    durationMinutes = 70,
                    intensity = "High",
                    drills = listOf(
                        "Wide crossover + sweep-through rip drills (4 x 10)",
                        "Between-legs into pull-up jumper combo (40 reps)",
                        "Full-court transition dribble under pressure"
                    ),
                    visionMode = "DRIBBLING"
                ),
                EliteDayPlan(
                    day = "Thu",
                    focus = "Post Turnaround & Pivot Footwork",
                    durationMinutes = 75,
                    intensity = "High",
                    drills = listOf(
                        "Mid-post catch, sweep, shoulder fade (30 makes/side)",
                        "Step-through up-and-under finishes (24 makes)",
                        "Triple-threat jab & read series with partner defender"
                    ),
                    visionMode = "ADVANCED_MOVE"
                ),
                EliteDayPlan(
                    day = "Fri",
                    focus = "Posterior Chain & Core Length",
                    durationMinutes = 65,
                    intensity = "Medium-High",
                    drills = listOf(
                        "Eccentric calf & Achilles resilience raises (3 x 12)",
                        "Single-leg hip hinges & core anti-extension",
                        "50 swish-only pressure free throws"
                    ),
                    visionMode = "SHOOTING"
                )
            ),
            inSeasonPlan = listOf(
                EliteDayPlan(
                    day = "Mon",
                    focus = "Elbow & High-Post Shot Calibration",
                    durationMinutes = 35,
                    intensity = "Low",
                    drills = listOf(
                        "Elbow catch-and-shoot & 1-dribble pull-ups (30 makes)",
                        "Turnaround fadeaway touch (10 each shoulder)",
                        "15 free throws"
                    ),
                    visionMode = "SHOOTING"
                ),
                EliteDayPlan(
                    day = "Wed",
                    focus = "Handle Fluidity & Achilles Care",
                    durationMinutes = 40,
                    intensity = "Low-Med",
                    drills = listOf(
                        "Light calf isometric holds & ankle mobility",
                        "Crossover pull-up half-speed rhythm reps (24 makes)",
                        "Wing 3PT catch-and-shoot maintenance (25 makes)"
                    ),
                    visionMode = "DRIBBLING"
                )
            )
        ),
        ElitePlayerProfile(
            id = "giannis_antetokounmpo",
            name = "Giannis Antetokounmpo",
            team = "Milwaukee Bucks",
            position = "PF",
            archetype = "Two-Way Rim Force & Defense",
            bioSummary = "Relentless rim pressure, stride-length Euro steps, help-side rim protection, and tireless full-court motor.",
            defaultFocusImprovements = listOf("Defense", "Finishing", "Vertical Jump"),
            recommendedTrainMode = "Gym / Strength",
            stats = EliteStatLine(
                ppg = "23.4",
                apg = "4.9",
                rpg = "9.8",
                fgPct = "54.5%",
                threePtPct = "28.6%",
                referenceLabel = "Career NBA Benchmark"
            ),
            offSeasonPlan = listOf(
                EliteDayPlan(
                    day = "Mon",
                    focus = "Power Strength & Explosive Drive",
                    durationMinutes = 90,
                    intensity = "Very High",
                    drills = listOf(
                        "Power clean / trap-bar jumps (4 x 4)",
                        "Heavy split squats & weighted chin-ups (4 x 6)",
                        "Sled pushes for contact drive force (5 x 15 yd)"
                    ),
                    visionMode = "ADVANCED_MOVE"
                ),
                EliteDayPlan(
                    day = "Tue",
                    focus = "Long-Stride Euro Step & Contact Finishing",
                    durationMinutes = 80,
                    intensity = "High",
                    drills = listOf(
                        "Transition two-dribble Euro-step dunk/layup (30 reps)",
                        "Spin-move rim seal vs pad defender (30 reps)",
                        "Drop-step power finish both blocks (30 makes)"
                    ),
                    visionMode = "ADVANCED_MOVE"
                ),
                EliteDayPlan(
                    day = "Wed",
                    focus = "Defensive Footwork & Help-Side Mobility",
                    durationMinutes = 70,
                    intensity = "High",
                    drills = listOf(
                        "Closeout-to-lateral slide recovery drills (6 x 30s)",
                        "Two-jump rebound & outlet pass conditioning (4 x 10)",
                        "Weak-side block timing & vertical contest discipline"
                    ),
                    visionMode = "ADVANCED_MOVE"
                ),
                EliteDayPlan(
                    day = "Fri",
                    focus = "Free Throw Rhythm & Mid-Range Touch",
                    durationMinutes = 75,
                    intensity = "Medium",
                    drills = listOf(
                        "Consistent breath + 1-routine 100 free throws",
                        "High-post face-up 15-foot bank/jumper (40 makes)",
                        "Short-roll drive-and-kick passing reps"
                    ),
                    visionMode = "SHOOTING"
                )
            ),
            inSeasonPlan = listOf(
                EliteDayPlan(
                    day = "Mon",
                    focus = "Free-Throw Routine & Rim Touch",
                    durationMinutes = 35,
                    intensity = "Low",
                    drills = listOf(
                        "30 locked-in routine free throws",
                        "Low-block touch hooks & Euro gather steps (20 reps)",
                        "Hip mobility & back recovery"
                    ),
                    visionMode = "SHOOTING"
                ),
                EliteDayPlan(
                    day = "Thu",
                    focus = "Power Maintenance & Defensive Walk-Through",
                    durationMinutes = 40,
                    intensity = "Medium",
                    drills = listOf(
                        "Low-volume explosive medicine-ball slams (3 x 6)",
                        "Defensive shell positioning & rebound box-outs",
                        "20 game-speed face-up jumpers"
                    ),
                    visionMode = "ADVANCED_MOVE"
                )
            )
        ),
        ElitePlayerProfile(
            id = "michael_jordan",
            name = "Michael Jordan",
            team = "Chicago Bulls",
            position = "SG",
            archetype = "Mid-Range Fadeaway & Competitor",
            bioSummary = "Relentless conditioning, lethal post turnaround fadeaway, explosive aerial finishing, and lockdown perimeter defense.",
            defaultFocusImprovements = listOf("Footwork", "Shooting", "Defense"),
            recommendedTrainMode = "Gym / Strength",
            era = PlayerEra.LEGEND,
            stats = EliteStatLine(
                ppg = "30.1",
                apg = "5.3",
                rpg = "6.2",
                fgPct = "49.7%",
                threePtPct = "32.7%",
                referenceLabel = "Career NBA Legend Benchmark"
            ),
            offSeasonPlan = listOf(
                EliteDayPlan(
                    day = "Mon",
                    focus = "Breakfast Club Strength & Agility",
                    durationMinutes = 75,
                    intensity = "Very High",
                    drills = listOf(
                        "Upper-body strength circuit: presses, pull-ups, rows (4 x 8)",
                        "Explosive box jumps & lateral cone shuffles (4 x 6)",
                        "Rotational core & grip endurance holds"
                    ),
                    visionMode = "ADVANCED_MOVE"
                ),
                EliteDayPlan(
                    day = "Tue",
                    focus = "Mid-Post Turnaround Fadeaway Lab",
                    durationMinutes = 90,
                    intensity = "High",
                    drills = listOf(
                        "Left/right block shoulder shimmy into fadeaway (50 makes each)",
                        "Triple-threat jab into 1-dribble pull-up elbow jumper (40 makes)",
                        "Up-and-under pump-fake counter finishes (24 makes)"
                    ),
                    visionMode = "SHOOTING"
                ),
                EliteDayPlan(
                    day = "Wed",
                    focus = "Lockdown On-Ball Defense & Steals",
                    durationMinutes = 70,
                    intensity = "High",
                    drills = listOf(
                        "Full-court mirror defensive slide sprints (6 x 30s)",
                        "Closeout-to-contest without fouling reps (20 reps)",
                        "Passing-lane read & transition finish drills"
                    ),
                    visionMode = "ADVANCED_MOVE"
                ),
                EliteDayPlan(
                    day = "Fri",
                    focus = "Fatigued Game-Speed Scoring",
                    durationMinutes = 85,
                    intensity = "Very High",
                    drills = listOf(
                        "17-foot sideline sprint series into immediate free throws (5 sets)",
                        "Double-clutch hang-time layup variations both hands (30 makes)",
                        "Clutch 1-dribble isolation shot clock drills (5s cap)"
                    ),
                    visionMode = "SHOOTING"
                )
            ),
            inSeasonPlan = listOf(
                EliteDayPlan(
                    day = "Mon",
                    focus = "Mid-Range & Free-Throw Routine",
                    durationMinutes = 40,
                    intensity = "Low-Med",
                    drills = listOf(
                        "25 elbow catch-and-shoot jumpers",
                        "15 turnaround fadeaways per block",
                        "25 game-focus free throws"
                    ),
                    visionMode = "SHOOTING"
                ),
                EliteDayPlan(
                    day = "Thu",
                    focus = "Breakfast Club Maintenance & Film",
                    durationMinutes = 45,
                    intensity = "Medium",
                    drills = listOf(
                        "Low-volume total-body strength maintenance",
                        "Hip mobility & Achilles flexibility routine",
                        "Film review studying opponent wing defenders"
                    ),
                    visionMode = "ADVANCED_MOVE"
                )
            )
        ),
        ElitePlayerProfile(
            id = "kobe_bryant",
            name = "Kobe Bryant",
            team = "Los Angeles Lakers",
            position = "SG",
            archetype = "Mamba Footwork & Precision",
            bioSummary = "Obsessive two-a-day discipline, encyclopedic pivot footwork, tough contested shot-making, and mental toughness.",
            defaultFocusImprovements = listOf("Footwork", "Shooting", "Conditioning"),
            recommendedTrainMode = "Solo",
            era = PlayerEra.LEGEND,
            stats = EliteStatLine(
                ppg = "25.0",
                apg = "4.7",
                rpg = "5.2",
                fgPct = "44.7%",
                threePtPct = "32.9%",
                referenceLabel = "Career NBA Legend Benchmark"
            ),
            offSeasonPlan = listOf(
                EliteDayPlan(
                    day = "Mon",
                    focus = "666 Track Conditioning & Agility",
                    durationMinutes = 75,
                    intensity = "Very High",
                    drills = listOf(
                        "Track sprints: 400m / 200m / 100m speed intervals",
                        "Plyometric bounding & lateral cutting (4 x 20 yd)",
                        "Lower-body endurance split squats (3 x 12/leg)"
                    ),
                    visionMode = "ADVANCED_MOVE"
                ),
                EliteDayPlan(
                    day = "Tue",
                    focus = "Triple-Threat Pivot & Footwork Mastery",
                    durationMinutes = 90,
                    intensity = "High",
                    drills = listOf(
                        "High-post sweep, jab, drop-step pivot chains (40 reps)",
                        "Step-through & spin-back turnaround jumpers (60 makes)",
                        "Weak-hand one-dribble pull-up bank shots (30 makes)"
                    ),
                    visionMode = "SHOOTING"
                ),
                EliteDayPlan(
                    day = "Thu",
                    focus = "High-Volume Game-Spot Shooting",
                    durationMinutes = 95,
                    intensity = "Very High",
                    drills = listOf(
                        "Make 100 mid-range shots from 5 key game spots",
                        "Curl off screens into rapid pull-up 2s and 3s (60 makes)",
                        "Fadeaway contest drill with hand in face (30 makes)"
                    ),
                    visionMode = "SHOOTING"
                ),
                EliteDayPlan(
                    day = "Fri",
                    focus = "Strength, Core & Defensive Grit",
                    durationMinutes = 70,
                    intensity = "High",
                    drills = listOf(
                        "Weighted push-ups, chin-ups & shoulder stability (4 x 8)",
                        "Low-stance defensive slide marathon (4 x 45s)",
                        "50 swish-only tired free throws"
                    ),
                    visionMode = "ADVANCED_MOVE"
                )
            ),
            inSeasonPlan = listOf(
                EliteDayPlan(
                    day = "Mon",
                    focus = "Pre-Game Footwork & Touch",
                    durationMinutes = 40,
                    intensity = "Low-Med",
                    drills = listOf(
                        "Close-range pivot form shots (30 makes)",
                        "Pinch-post jab & turn jumpers (20 makes)",
                        "15 rhythm free throws & ankle mobility"
                    ),
                    visionMode = "SHOOTING"
                ),
                EliteDayPlan(
                    day = "Wed",
                    focus = "Film Study & Recovery Sharpness",
                    durationMinutes = 45,
                    intensity = "Medium",
                    drills = listOf(
                        "Study defender closeout footwork on tape",
                        "Controlled mid-range pull-up maintenance (35 makes)",
                        "Ice/contrast recovery & wrist/finger care"
                    ),
                    visionMode = "SHOOTING"
                )
            )
        ),
        ElitePlayerProfile(
            id = "shaquille_oneal",
            name = "Shaquille O'Neal",
            team = "Los Angeles Lakers",
            position = "C",
            archetype = "Dominant Post Force & Power",
            bioSummary = "Unstoppable low-block seal position, lightning-quick drop-step footwork, explosive two-hand rim finishes, and paint defense.",
            defaultFocusImprovements = listOf("Finishing", "Footwork", "Defense"),
            recommendedTrainMode = "Gym / Strength",
            era = PlayerEra.LEGEND,
            stats = EliteStatLine(
                ppg = "23.7",
                apg = "2.5",
                rpg = "10.9",
                fgPct = "58.2%",
                threePtPct = "4.5%",
                referenceLabel = "Career NBA Legend Benchmark"
            ),
            offSeasonPlan = listOf(
                EliteDayPlan(
                    day = "Mon",
                    focus = "Heavy Power & Base Stability",
                    durationMinutes = 75,
                    intensity = "Very High",
                    drills = listOf(
                        "Leg press / trap-bar squat for post anchor strength (4 x 6)",
                        "Standing overhead press & heavy rows (4 x 6)",
                        "Core anti-rotation bracing vs contact"
                    ),
                    visionMode = "ADVANCED_MOVE"
                ),
                EliteDayPlan(
                    day = "Tue",
                    focus = "Black Tornado Drop-Step & Jump Hook",
                    durationMinutes = 80,
                    intensity = "High",
                    drills = listOf(
                        "Low-block deep seal + spin drop-step power finish (40 reps)",
                        "Middle jump hook both shoulders vs pad defender (40 makes)",
                        "Quick seal re-post & outlet pass reads (20 reps)"
                    ),
                    visionMode = "ADVANCED_MOVE"
                ),
                EliteDayPlan(
                    day = "Thu",
                    focus = "Low-Impact Cardio & Rebound Dominance",
                    durationMinutes = 60,
                    intensity = "High",
                    drills = listOf(
                        "Swimming / bike intervals for big-man joint protection (25 min)",
                        "Two-hand high-point rebound & chin-the-ball drills (3 x 12)",
                        "Free-throw arc & breath-reset routine (80 reps)"
                    ),
                    visionMode = "SHOOTING"
                ),
                EliteDayPlan(
                    day = "Sat",
                    focus = "Rim Protection & Hip Mobility",
                    durationMinutes = 55,
                    intensity = "Medium",
                    drills = listOf(
                        "Verticality contest rule drills without fouling (20 reps)",
                        "Hip flexor, knee & lower-back mobility circuit",
                        "50 close-range Mikan glass touch finishes"
                    ),
                    visionMode = "ADVANCED_MOVE"
                )
            ),
            inSeasonPlan = listOf(
                EliteDayPlan(
                    day = "Mon",
                    focus = "Low-Block Touch & Free Throws",
                    durationMinutes = 35,
                    intensity = "Low",
                    drills = listOf(
                        "20 soft jump hooks left & right block",
                        "15 power drop-step finishes",
                        "30 calm-tempo routine free throws"
                    ),
                    visionMode = "SHOOTING"
                ),
                EliteDayPlan(
                    day = "Thu",
                    focus = "Joint Recovery & Defensive Positioning",
                    durationMinutes = 40,
                    intensity = "Low-Med",
                    drills = listOf(
                        "Low-impact bike flush (15 min)",
                        "Pick-and-roll drop coverage footwork walk-through",
                        "Ankle, knee & back decompression stretch"
                    ),
                    visionMode = "ADVANCED_MOVE"
                )
            )
        ),
        ElitePlayerProfile(
            id = "allen_iverson",
            name = "Allen Iverson",
            team = "Philadelphia 76ers",
            position = "PG/SG",
            archetype = "Killer Crossover & Fearless Speed",
            bioSummary = "Iconic wide-stance crossover, blistering burst speed, fearless paint finishing against giants, and relentless motor.",
            defaultFocusImprovements = listOf("Dribbling", "Speed & Agility", "Finishing"),
            recommendedTrainMode = "Solo",
            era = PlayerEra.LEGEND,
            stats = EliteStatLine(
                ppg = "26.7",
                apg = "6.2",
                rpg = "3.7",
                fgPct = "42.5%",
                threePtPct = "31.3%",
                referenceLabel = "Career NBA Legend Benchmark"
            ),
            offSeasonPlan = listOf(
                EliteDayPlan(
                    day = "Mon",
                    focus = "Killer Crossover & Shiftiness",
                    durationMinutes = 75,
                    intensity = "Very High",
                    drills = listOf(
                        "Wide-step hard crossover into explosive blow-by (40 reps)",
                        "Hesitation & double-cross rhythm combos (5 x 60s)",
                        "Low quick-twitch pounds under knee height (10 min)"
                    ),
                    visionMode = "DRIBBLING"
                ),
                EliteDayPlan(
                    day = "Wed",
                    focus = "Sprint Burst & Deceleration Agility",
                    durationMinutes = 70,
                    intensity = "Very High",
                    drills = listOf(
                        "Full-court sprint with sudden stop-and-pop jumpers (8 sets)",
                        "Pro agility 5-10-5 shuttle runs (6 rounds)",
                        "Calf & ankle explosive resilience hops"
                    ),
                    visionMode = "ADVANCED_MOVE"
                ),
                EliteDayPlan(
                    day = "Fri",
                    focus = "Fearless High-Arc Finishing & Pull-Ups",
                    durationMinutes = 80,
                    intensity = "High",
                    drills = listOf(
                        "High-glass scoop & runner finishes vs tall contest (40 makes)",
                        "Off-screen curl into 1-dribble pull-up elbow shot (40 makes)",
                        "Fast-break Euro & spin counters (24 reps)"
                    ),
                    visionMode = "ADVANCED_MOVE"
                )
            ),
            inSeasonPlan = listOf(
                EliteDayPlan(
                    day = "Mon",
                    focus = "Handle Rhythm & Quick Release",
                    durationMinutes = 35,
                    intensity = "Low-Med",
                    drills = listOf(
                        "10-min freestyle crossover & hesitation warmup",
                        "High-glass floaters both hands (20 makes)",
                        "25 catch-and-shoot elbow & wing jumpers"
                    ),
                    visionMode = "DRIBBLING"
                ),
                EliteDayPlan(
                    day = "Wed",
                    focus = "Recovery & Shot-Clock Finishing",
                    durationMinutes = 40,
                    intensity = "Low",
                    drills = listOf(
                        "Lower-body ice/stretch & hip decompression",
                        "Light transition layup timing reps",
                        "20 game-pace free throws"
                    ),
                    visionMode = "SHOOTING"
                )
            )
        ),
        ElitePlayerProfile(
            id = "magic_johnson",
            name = "Magic Johnson",
            team = "Los Angeles Lakers",
            position = "PG",
            archetype = "Showtime Vision & Floor General",
            bioSummary = "Unmatched open-court passing precision, tall point-guard ball handling, post-up playmaking, and winning tempo control.",
            defaultFocusImprovements = listOf("Basketball IQ", "Dribbling", "Conditioning"),
            recommendedTrainMode = "Team Practice",
            era = PlayerEra.LEGEND,
            stats = EliteStatLine(
                ppg = "19.5",
                apg = "11.2",
                rpg = "7.2",
                fgPct = "52.0%",
                threePtPct = "30.3%",
                referenceLabel = "Career NBA Legend Benchmark"
            ),
            offSeasonPlan = listOf(
                EliteDayPlan(
                    day = "Mon",
                    focus = "Heads-Up Transition Handle & Tempo",
                    durationMinutes = 75,
                    intensity = "High",
                    drills = listOf(
                        "Full-court speed dribble scanning flashing targets (10 reps)",
                        "No-look & bounce-pass pocket accuracy drills (40 passes)",
                        "Two-ball rhythmic control series (10 min)"
                    ),
                    visionMode = "DRIBBLING"
                ),
                EliteDayPlan(
                    day = "Wed",
                    focus = "Point-Guard Post Playmaking & Hook",
                    durationMinutes = 75,
                    intensity = "High",
                    drills = listOf(
                        "Back-down post seal into skip/cutter pass reads (30 reps)",
                        "Baby sky-hook finish middle & baseline (30 makes)",
                        "Triple-threat mid-range bank & free-throw touch"
                    ),
                    visionMode = "ADVANCED_MOVE"
                ),
                EliteDayPlan(
                    day = "Fri",
                    focus = "Showtime 5v5 Fast-Break Reads",
                    durationMinutes = 80,
                    intensity = "High",
                    drills = listOf(
                        "3-on-2 / 2-on-1 full-speed advantage finishing",
                        "Trail-break decision scrimmages (5s shot clock)",
                        "Core endurance & hip mobility cooldown"
                    ),
                    visionMode = "ADVANCED_MOVE"
                )
            ),
            inSeasonPlan = listOf(
                EliteDayPlan(
                    day = "Mon",
                    focus = "Passing Precision & Free Throws",
                    durationMinutes = 35,
                    intensity = "Low",
                    drills = listOf(
                        "Wall & partner crisp bounce-pass warmup (50 passes)",
                        "20 baby hook finishes both shoulders",
                        "25 routine free throws"
                    ),
                    visionMode = "SHOOTING"
                ),
                EliteDayPlan(
                    day = "Thu",
                    focus = "Opponent Film & Half-Court Sets",
                    durationMinutes = 40,
                    intensity = "Low-Med",
                    drills = listOf(
                        "Tactical breakdown of opponent transition defense",
                        "Walk-through pick-and-roll weak-side reads",
                        "Light conditioning flush & stretching"
                    ),
                    visionMode = "DRIBBLING"
                )
            )
        ),
        ElitePlayerProfile(
            id = "tim_duncan",
            name = "Tim Duncan",
            team = "San Antonio Spurs",
            position = "PF/C",
            archetype = "Fundamental Bank Shot & Anchor",
            bioSummary = "Textbook footwork, automatic 45-degree bank shot, disciplined rim protection, and timeless longevity habits.",
            defaultFocusImprovements = listOf("Shooting", "Footwork", "Defense"),
            recommendedTrainMode = "Partner",
            era = PlayerEra.LEGEND,
            stats = EliteStatLine(
                ppg = "19.0",
                apg = "3.0",
                rpg = "10.8",
                fgPct = "50.6%",
                threePtPct = "17.9%",
                referenceLabel = "Career NBA Legend Benchmark"
            ),
            offSeasonPlan = listOf(
                EliteDayPlan(
                    day = "Mon",
                    focus = "45-Degree Glass Bank Shot Lab",
                    durationMinutes = 70,
                    intensity = "Medium-High",
                    drills = listOf(
                        "Wing bank shot catch-and-shoot both sides (50 makes)",
                        "Face-up jab into 1-dribble bank jumper (30 makes)",
                        "Free-throw line elbow steady touch (40 makes)"
                    ),
                    visionMode = "SHOOTING"
                ),
                EliteDayPlan(
                    day = "Wed",
                    focus = "Low-Block Fundamentals & Pivot",
                    durationMinutes = 75,
                    intensity = "High",
                    drills = listOf(
                        "Drop-step, step-through & shoulder-fake finishes (40 reps)",
                        "Short-roll catch & high-low interior pass reads",
                        "Box-out contact & two-hand outlet pass drills"
                    ),
                    visionMode = "ADVANCED_MOVE"
                ),
                EliteDayPlan(
                    day = "Fri",
                    focus = "Low-Impact Strength & Longevity",
                    durationMinutes = 65,
                    intensity = "Medium",
                    drills = listOf(
                        "Pool/bike cardio intervals for knee preservation (20 min)",
                        "Controlled posterior chain & core balance circuit",
                        "Defensive verticality & closeout footwork reps"
                    ),
                    visionMode = "ADVANCED_MOVE"
                )
            ),
            inSeasonPlan = listOf(
                EliteDayPlan(
                    day = "Mon",
                    focus = "Bank Shot Calibration & Mobility",
                    durationMinutes = 35,
                    intensity = "Low",
                    drills = listOf(
                        "20 textbook bank shots each side",
                        "15 close-range jump hooks",
                        "Knee isometric holds & hip stretch"
                    ),
                    visionMode = "SHOOTING"
                ),
                EliteDayPlan(
                    day = "Thu",
                    focus = "Defensive Anchor Film & Touch",
                    durationMinutes = 35,
                    intensity = "Low-Med",
                    drills = listOf(
                        "Study pick-and-roll team rotation film",
                        "Light elbow pop jumpers (25 makes)",
                        "20 calm routine free throws"
                    ),
                    visionMode = "SHOOTING"
                )
            )
        ),
        ElitePlayerProfile(
            id = "larry_bird",
            name = "Larry Bird",
            team = "Boston Celtics",
            position = "SF/PF",
            archetype = "Clutch Shooting & High-IQ Wing",
            bioSummary = "High-release shooting touch, instant catch-and-shoot readiness, deceptive pump-fake reads, and elite team playmaking.",
            defaultFocusImprovements = listOf("Shooting", "Basketball IQ", "Footwork"),
            recommendedTrainMode = "Partner",
            era = PlayerEra.LEGEND,
            stats = EliteStatLine(
                ppg = "24.3",
                apg = "6.3",
                rpg = "10.0",
                fgPct = "49.6%",
                threePtPct = "37.6%",
                referenceLabel = "Career NBA Legend Benchmark"
            ),
            offSeasonPlan = listOf(
                EliteDayPlan(
                    day = "Mon",
                    focus = "High-Release Spot & Off-Screen 3s",
                    durationMinutes = 80,
                    intensity = "High",
                    drills = listOf(
                        "500-shot progression: form, elbow, corners, top-of-key",
                        "Pindown & flare quick-trigger catch-and-shoot (60 makes)",
                        "One-motion high-arc free-throw focus (50 makes)"
                    ),
                    visionMode = "SHOOTING"
                ),
                EliteDayPlan(
                    day = "Wed",
                    focus = "Pump-Fake Reads & Touch Passing",
                    durationMinutes = 75,
                    intensity = "Medium-High",
                    drills = listOf(
                        "Shot-fake + 1-dribble side-step jumper (40 makes)",
                        "High-post elbow touch passes & backdoor cuts (30 reps)",
                        "Both-hand finishing & rebounding anticipation"
                    ),
                    visionMode = "SHOOTING"
                ),
                EliteDayPlan(
                    day = "Fri",
                    focus = "Clutch Pressure & Conditioning",
                    durationMinutes = 70,
                    intensity = "High",
                    drills = listOf(
                        "Game-winner 3-spot consecutive makes challenge",
                        "Baseline runouts & half-court tactical conditioning",
                        "Back, core & hip mobility longevity block"
                    ),
                    visionMode = "SHOOTING"
                )
            ),
            inSeasonPlan = listOf(
                EliteDayPlan(
                    day = "Mon",
                    focus = "Shooting Rhythm & Arc Maintenance",
                    durationMinutes = 35,
                    intensity = "Low",
                    drills = listOf(
                        "25 close form shots focusing on backspin",
                        "30 corner & wing catch-and-shoot 3s",
                        "20 game-routine free throws"
                    ),
                    visionMode = "SHOOTING"
                ),
                EliteDayPlan(
                    day = "Thu",
                    focus = "Core Care & Tactical Reads",
                    durationMinutes = 40,
                    intensity = "Low-Med",
                    drills = listOf(
                        "Lower-back stabilization & hamstring stretch",
                        "High-post passing & shot-fake timing walk-through",
                        "Light elbow jumpers (25 makes)"
                    ),
                    visionMode = "SHOOTING"
                )
            )
        )
    )

    fun findById(id: String): ElitePlayerProfile? = players.firstOrNull { it.id == id }
}
