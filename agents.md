# Gainy - AI & Developer Guide

This document serves as a guide for AI agents and developers to understand the project structure, architecture, and coding standards of **Gainy**, a local-first workout tracking application.

## 1. Project Overview
Gainy is designed to be a lightweight, privacy-focused training tracker. It emphasizes routines, workout sessions, notes, and Personal Record (PR) tracking.

## 2. Modules (Kotlin Multiplatform)
- `shared/` – KMP library (Android + iOS). Almost all code lives in `src/commonMain`.
  - `androidMain`: database builder, `SharedPreferencesStore`, Android dynamic color.
  - `iosMain`: database builder, `UserDefaultsStore`, `MainViewController` (entry point called from Swift).
  - `commonMain/composeResources/files/exercises.json`: bundled exercise library (free-exercise-db, public domain).
- `androidApp/` – Android application; `GainyApplication` owns the single `AppContainer`, `MainActivity` calls `App(container)`.
- `iosApp/` – Xcode project; `ContentView.swift` hosts `MainViewController`.

Keep `commonMain` free of `java.*` / `android.*` APIs: use `core/Platform.kt` (`randomId()`, `currentTimeMillis()`),
kotlinx-datetime, and `expect`/`actual` for anything platform-specific.

## 3. Architecture: Clean Architecture + MVVM
The project follows a separation of concerns across three primary layers:

### A. Domain Layer (`com.kvrae.gainy.domain`)
- **Models (`model/`)**: Pure Kotlin data classes (`Exercise`, `Routine`, `Workout`, `WorkoutSet`, `PersonalRecord`, `ChatMessage`).
  A `Workout` with `endedAt == null` is the active (in-progress) workout; there is at most one.
  Sets start as planned (`isCompleted = false`, pre-filled from routine targets or the last session) and are
  checked off; finishing a workout deletes unchecked sets. Weights are always stored in **kilograms**; convert
  with `kgTo`/`toKg` (`usecase/Units.kt`) and format with `formatWeight`/`asWeight()` using `LocalWeightUnit`.
- **Settings**: `UserSettings` (weight unit, default rest) via `SettingsRepository`, stored in `KeyValueStore`.
- **Progress (`ProgressModels.kt`, `BodyMeasurement.kt`)**: `LoggedSet` (a completed set of a finished workout, from
  `WorkoutRepository.observeLoggedSets()`) feeds all statistics. Body measurements are stored in kg / % / cm.
- **Repository Interfaces (`repository/`)**: `ExerciseRepository`, `RoutineRepository`, `WorkoutRepository`,
  `BodyMeasurementRepository`, `SettingsRepository`, `AiRepository`.
- **Logic (`usecase/`)**: pure, unit-tested functions: `estimateOneRepMax`, units, superset grouping, plate calculator,
  and `Progress.kt` (exercise records, per-session history, `recordsByWorkout` for PR badges, weekly sets per muscle,
  weekly streak). Compute statistics here, not in ViewModels or SQL.

### B. Data Layer (`com.kvrae.gainy.data`)
- **Database (`local/`)**: Room KMP (`AppDatabase`, entities, DAOs, `Mappers.kt`) with the bundled SQLite driver.
  Schemas are exported to `shared/schemas/`; bump the version and add a migration for every schema change.
- **Implementations (`repository/`)**: Room-backed `ExerciseRepositoryImpl` (also seeds the library on first launch),
  `RoutineRepositoryImpl`, `WorkoutRepositoryImpl` (PRs are derived from working sets), and `AiRepositoryImpl`.
- **Rest timer (`timer/RestTimer`)**: app-wide, persisted end time; platforms supply a `RestTimerNotifier`
  (Android: notification + alarm in `androidApp/.../timer/`; iOS: `IosRestTimerNotifier`).
- **Legacy import (`legacy/`)**: one-time import of the pre-Room JSON blob from `KeyValueStore` (`storage/`).
- **Remote (`remote/`)**: `GeminiApi`, a Ktor client for the Gemini REST `generateContent` endpoint.
- **DI (`di/AppContainer`)**: manual container, one per process; runs seeding + legacy import and exposes `isReady`.

### C. Presentation Layer (`com.kvrae.gainy.presentation`)
- **State Management**: UDF with ViewModels exposing `uiState`.
- **Charts (`charts/`)**: dependency-free Canvas `LineChart`, `ColumnChart` and `HorizontalBars` inside `ChartCard`,
  which adds a title and a table view. One series per chart, no dual axes, values in text colors, tap for tooltips.
- **Navigation**: type-safe `@Serializable` routes in `navigation/Routes.kt`; bottom tabs are `TopLevelDestination`
  (Home, Routines, History, Exercises). Workout, chat, routine editor and exercise detail are full-screen routes.
- **Screens**: `dashboard/`, `routines/` (list + editor + `ExercisePickerDialog`), `exercises/`, `history/`
  (list + editable `WorkoutDetailScreen`), `workout/` (set table `SetRow`, `RestTimerBar`, `PlateCalculatorDialog`),
  `settings/`, `chat/`. Platform-only settings are injected through `App(platformSettings = …)`.
- **AI Assistant**: `ChatScreen` uses **Gemini 2.5 Flash** via an API key.
- **Common**: Reusable components in `presentation/common/`.

## 4. Tech Stack & Best Practices
- **UI**: Compose Multiplatform with **Material 3**.
- **AI**: Gemini REST API through **Ktor** (OkHttp engine on Android, Darwin on iOS).
- **Navigation**: JetBrains Compose Navigation with a single `NavHost` (`ScreenNavigation.kt`).
- **ViewModels**: JetBrains lifecycle-viewmodel, created with `viewModel { }` (per destination where possible).
- **State**: ViewModels expose `StateFlow`s built from repository `Flow`s; collect with `collectAsStateWithLifecycle()`.
  Text fields keep local state and write through to the database, so typing never round-trips through Room.
- **Kotlin**: Coroutines, Flows, and KTX extensions.

## 5. AI Assistant (Gemini) Integration
- **API Key**: Android reads `GEMINI_API_KEY` from `local.properties` (BuildConfig); iOS reads it from `iosApp/Configuration/Secrets.xcconfig` via Info.plist.
- **Prompting**: The full chat history is sent with each request for context-aware conversations.
- **Model**: `GeminiApi.DEFAULT_MODEL` (`gemini-2.5-flash`).

## 6. Development Guidelines
- **Adding Features**: Follow the Model -> Repository -> ViewModel -> UI flow.
- **UI Components**: Keep components small and reusable. Use Material 3 tokens.
- **Persistence**: change entities + DAOs, bump `AppDatabase.version`, add a migration, and commit the new schema JSON.
- **Tests**: `commonTest` runs on the JVM via `./gradlew :shared:testAndroidHostTest`; DAOs are faked in `fakes/`.
- **Commits**: keep them small, one logical step each.
