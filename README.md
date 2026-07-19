# Gainy

![Android](https://img.shields.io/badge/Platform-Android-brightgreen.svg)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-blue.svg)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack_Compose-4285F4.svg)
![Gemini](https://img.shields.io/badge/AI-Gemini_Flash-orange.svg)
![License](https://img.shields.io/badge/License-MIT-yellow.svg)

Gainy is a local-first training tracker designed for high-performance workout logging and intelligent routine management. It combines privacy-focused data ownership with advanced AI assistance to optimize your training journey.

## Architecture

The project is built on Clean Architecture principles and MVVM (Model-View-ViewModel) pattern to ensure maintainability, testability, and scalability.

- **Domain Layer**: Contains core business logic, entities, and repository interfaces.
- **Data Layer**: Handles persistence via JSON serialization and communicates with the Google Gemini API.
- **Presentation Layer**: Built entirely with Jetpack Compose using Unidirectional Data Flow.

## Key Features

- **Routine Management**: Create and manage custom workout templates.
- **Session Tracking**: Real-time logging of sets, reps, and weight with integrated rest timers.
- **Personal Records**: Automated tracking of progress and estimated 1RM calculations.
- **AI Assistant**: Integration with Gemini 1.5 Flash for training advice and routine suggestions.
- **Privacy First**: All workout data is stored locally on your device.

## Tech Stack

- **Language**: Kotlin
- **UI Framework**: Jetpack Compose
- **Design System**: Material 3
- **Navigation**: Compose Navigation
- **AI Integration**: Google AI SDK (Gemini)
- **Dependency Management**: Version Catalogs (libs.versions.toml)

## Getting Started

### Prerequisites

- Android Studio Ladybug or newer.
- Android SDK 36 (target).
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
6. Build and run the application on an emulator or physical device.

## Contributing

Contributions are welcome. Please ensure that any new code follows the established Clean Architecture patterns and maintains the local-first philosophy.

## License

This project is licensed under the MIT License.
