# BasketMotion AI — Technical Documentation (V1.0)

## 1. Architecture Overview
BasketMotion AI follows **Clean Architecture + MVVM** organized by feature and core infrastructure layers inside `com.example`:
- `core/common/`: `UiState` sealed hierarchy (`Loading`, `Success`, `Error`), `AppLanguage` (`en`, `fr`, `ar` RTL).
- `core/security/`: `AppCheckInitializer` (`DebugAppCheckProviderFactory` for debug builds, `RecaptchaAppCheckProviderFactory` for release) and `FirestoreErrorHandler`.
- `core/designsystem/`: Material 3 dark athletic palette (`ObsidianBg`, `CourtGold`, `ElectricCyan`, `EmeraldSuccess`), bundled typography (`Chakra Petch`, `Plus Jakarta Sans`, `JetBrains Mono` in `res/font/`), and reusable telemetry components (`GlassCourtCard`, `ScoreRing`, `TelemetryStatCard`).
- `core/ai/`: Modular on-device computer vision biomechanics engine (`PoseGeometry`, `ShootingAnalyzer`, `DribblingAnalyzer`, `AdvancedMovesAnalyzer`, `MovementAnalysisEngine`).
- `core/camera/`: CameraX `LifecycleCameraController` + ML Kit Pose Detection (`CameraPoseView`) + ML Kit Barcode Scanning (`QrScannerPreview`) + ZXing QR bitmap generator (`QrCodeUtils`).
- `core/database/`: Room offline cache (`BasketMotionDatabase`, `LocalTrainingSessionEntity`, `LocalExerciseProgressEntity`) + DataStore (`PreferencesManager`).
- `core/navigation/`: Type-safe `@Serializable AppRoute` sealed destinations for Navigation Compose.
- `domain/model/`: Firestore-annotated models (`@Keep`, `@IgnoreExtraProperties`) and static training/move catalogs (`BasketMotionCatalog`).
- `data/repository/`: `AuthManager`, `PlayerRepository`, `TrainingRepository`, `SocialRepository`, and `AiCoachRepository`.
- `feature/*`: Feature ViewModels and Jetpack Compose screens across all 19 routes.

---

## 2. Database & Security Architecture

### Cloud Firestore Named Database
All repositories bind explicitly to the provisioned named Firestore database:
```kotlin
FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
```

### Collections & Ownership Model (`firestore.rules`)
- `users/{userId}` — Private account document (`displayName`, `email`, `language`, `notificationsEnabled`, `publicProfile`, `onboardingCompleted`). Owner-only read/write.
  - `users/{userId}/training_sessions/{sessionId}` — Owner-only biomechanical session records.
  - `users/{userId}/exercise_history/{historyId}` — Owner-only completed program drills.
  - `users/{userId}/ai_analysis/{analysisId}` — Owner-only generated Gemini AI Coach analyses/plans.
  - `users/{userId}/notifications/{notificationId}` — Readable/updatable/deletable by owner; creatable by signed-in sender (`senderId == request.auth.uid`).
- `player_profiles/{userId}` — Publicly discoverable when `discoverable == true` (or always readable by owner); writable only by owner (`userId == request.auth.uid`).
- `friend_requests/{requestId}` — Readable/updatable/deletable only by participants (`request.auth.uid in resource.data.participantUids`).
- `teams/{teamId}` — Readable by members or when `discoverable == true`; joinable by authenticated players adding only their own UID (`memberUids` size +1, immutable `ownerId`/`joinCode`).
- `challenges/{challengeId}` — 1v1, 3v3, 5v5 lobbies; readable by participants or open lobbies; participants may join open lobbies and submit scores (`creatorId`, `mode`, `category`, `targetReps` immutable).

### Local Room Persistence
`BasketMotionDatabase` caches `local_training_sessions` and `local_exercise_progress` for resilient offline inspection.

---

## 3. AI Biomechanics & Cloud Coaching Pipeline
1. **On-Device Frame Pipeline**: `CameraPoseView` binds `LifecycleCameraController` (`IMAGE_ANALYSIS`, `STRATEGY_KEEP_ONLY_LATEST`), converts each frame to `InputImage`, runs `PoseDetection` (`STREAM_MODE`), normalizes 15 core body landmarks to `[0f..1f]` (mirroring `x` on front camera), and passes a `PoseFrame` to `MovementAnalysisEngine`.
2. **Shooting FSM**: Tracks `IDLE -> PREPARATION -> LOADING -> RELEASE -> FOLLOW_THROUGH`, computing knee angle (`hip-knee-ankle`), elbow angle (`shoulder-elbow-wrist`), torso tilt (`shoulderMid-hipMid`), and ankle-to-shoulder stance ratio.
3. **Dribbling & Advanced Moves**: Evaluates wrist vertical velocity cycles, midline crossing (`wrist.x` vs `hipMid.x`), depth/hip wrap (`z`), shoulder span inversion (`spin_move`), lateral hip reversals (`euro_step`), deceleration stance (`step_back`), torso lean (`fadeaway`), and asymmetric knee drive (`layup`).
4. **Cloud AI Coach**: `AiCoachRepository` invokes `Firebase.ai.generativeModel(...)` (`gemini-4-hydrogen` with automatic failover to `gemini-3.5-flash-lite` on timeout/transient errors), injecting the player's profile, position, ratings, language, and last 5 sessions into system/context prompts. Structured training plans use `Schema.obj(...)` JSON generation.

---

## 4. Verification & Testing
- **Firestore Security Rules Emulator Tests**: `firestore.test.js` verified via `FIRESTORE_EMULATOR_HOST=127.0.0.1:8085 node --test firestore.test.js` (7/7 tests passing).
- **JVM Biomechanics Unit Tests**: `BiomechanicsAnalyzerTest.kt` tests `PoseGeometry`, 5-phase `ShootingAnalyzer`, `DribblingAnalyzer`, and `AdvancedMovesAnalyzer`.
- **Robolectric Integration Tests**: `ExampleRobolectricTest.kt` (`@Config(sdk = [36])`) tests `strings.xml` branding, EN/FR/AR RTL localization, ZXing QR generation, and `BasketMotionCatalog`.
