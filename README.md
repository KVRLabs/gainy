# Gainy

![Android](https://img.shields.io/badge/Platform-Android-brightgreen.svg)
![iOS](https://img.shields.io/badge/Platform-iOS-lightgrey.svg)
![Kotlin](https://img.shields.io/badge/Kotlin_Multiplatform-2.3.0-blue.svg)
![Compose Multiplatform](https://img.shields.io/badge/UI-Compose_Multiplatform-4285F4.svg)
![Gemini](https://img.shields.io/badge/AI-Gemini_Flash-orange.svg)
![License](https://img.shields.io/badge/License-MIT-yellow.svg)

Gainy is a local-first training tracker designed for high-performance workout logging and intelligent routine management. It combines privacy-focused data ownership with advanced AI assistance to optimize your training journey.

## Architecture

The project is built on Clean Architecture principles and MVVM (Model-View-ViewModel) pattern to ensure maintainability, testability, and scalability.

- **Domain Layer**: Contains core business logic, entities, and repository interfaces.
- **Data Layer**: Stores data in a local Room/SQLite database and communicates with the Google Gemini API.
- **Presentation Layer**: Built entirely with Compose Multiplatform using Unidirectional Data Flow, shared by Android and iOS.

### Project structure

```
shared/       Kotlin Multiplatform module: domain, data, UI (commonMain)
              + platform code (androidMain/iosMain: database builder, key-value store;
                iosMain: MainViewController)
shared/schemas/  Exported Room database schemas
androidApp/   Android application (MainActivity, resources)
iosApp/       Xcode project hosting the shared Compose UI
```

## Key Features

- **Exercise Library**: ~900 built-in exercises with muscles, equipment and instructions; search and filter by muscle.
- **Routine Management**: Build routines from the library with target sets, reps, weight and rest per exercise.
- **Session Tracking**: Sets are pre-filled from your routine targets or last session, with last session's numbers
  shown alongside; check them off as you go. Warm-up, drop and failure sets, RPE, supersets and swipe to delete.
  The workout in progress is saved as you go, so it survives the app being closed.
- **Rest Timer**: Starts automatically when you check off a set, with per-exercise rest times, and alerts you in the
  background when rest is over.
- **Plate Calculator** and **kg / lb** units.
- **History**: Past workouts with per-exercise summaries and total volume; open one to edit or delete it.
- **Personal Records**: Heaviest weight, best estimated 1RM, best set volume and rep records (1–12 reps) per exercise,
  from working sets (warm-ups excluded). Workouts that set a record get a PR badge.
- **Progress**: Per-exercise charts (est. 1RM, heaviest set, volume over 3 months, a year or all time), a workout
  calendar, weekly streak, and working sets per muscle each week. Every chart has a table view.
- **Body Measurements**: Log body weight, body fat and eight tape measurements (cm or in, following the weight unit),
  with a chart for each.
- **AI Assistant**: Integration with Gemini 2.5 Flash for training advice and routine suggestions.
- **Privacy First**: All workout data is stored locally on your device.

## Tech Stack

- **Language**: Kotlin
- **Platforms**: Kotlin Multiplatform (Android, iOS)
- **UI Framework**: Compose Multiplatform
- **Design System**: Material 3
- **Navigation**: Compose Multiplatform Navigation
- **Persistence**: Room (Kotlin Multiplatform) with bundled SQLite
- **AI Integration**: Gemini REST API via Ktor
- **Dependency Management**: Version Catalogs (libs.versions.toml)

## Getting Started

### Prerequisites

- Android Studio (with the Kotlin Multiplatform plugin) or IntelliJ IDEA.
- Android SDK 36 (target).
- For iOS: a Mac with Xcode 16+.
- A Gemini API Key from Google AI Studio.

### Installation

1. Clone the repository to your local machine.
2. Open the project in Android Studio.
3. Create a `local.properties` file in the root directory if it does not exist.
4. Add your Gemini API key to `local.properties`:
   ```properties
   GEMINI_API_KEY=your_api_key_here
   ```
5. Sync the project with Gradle files.
6. Build and run the `androidApp` configuration on an emulator or physical device
   (or `./gradlew :androidApp:installDebug`).

Run the unit tests with `./gradlew :shared:testAndroidHostTest`.

### iOS

1. Copy `iosApp/Configuration/Secrets.xcconfig.template` to `iosApp/Configuration/Secrets.xcconfig`
   and set `GEMINI_API_KEY` (and `TEAM_ID` to run on a device).
2. Open `iosApp/iosApp.xcodeproj` in Xcode and run the `iosApp` scheme.
   The "Compile Kotlin Framework" build phase builds the `Shared` framework through Gradle.

## Contributing

Contributions are welcome. Please ensure that any new code follows the established Clean Architecture patterns and maintains the local-first philosophy.

## License

This project is licensed under the MIT License.

The bundled exercise library comes from [free-exercise-db](https://github.com/yuhonas/free-exercise-db) (public domain, The Unlicense).
