# Gainy - AI & Developer Guide

This document serves as a guide for AI agents and developers to understand the project structure, architecture, and coding standards of **Gainy**, a local-first workout tracking application.

## 1. Project Overview
Gainy is designed to be a lightweight, privacy-focused training tracker. It emphasizes routines, workout sessions, notes, and Personal Record (PR) tracking.

## 2. Modules (Kotlin Multiplatform)
- `shared/` – KMP library (Android + iOS). Almost all code lives in `src/commonMain`.
  - `androidMain`: `SharedPreferencesStore`, Android dynamic color.
  - `iosMain`: `UserDefaultsStore`, `MainViewController` (entry point called from Swift).
- `androidApp/` – Android application; `MainActivity` builds an `AppContainer` and calls `App(container)`.
- `iosApp/` – Xcode project; `ContentView.swift` hosts `MainViewController`.

Keep `commonMain` free of `java.*` / `android.*` APIs: use `core/Platform.kt` (`randomId()`, `currentTimeMillis()`),
kotlinx-datetime, and `expect`/`actual` for anything platform-specific.

## 3. Architecture: Clean Architecture + MVVM
The project follows a separation of concerns across three primary layers:

### A. Domain Layer (`com.kvrae.gainy.domain`)
- **Entities (`model/`)**: Pure Kotlin data classes (e.g., `WorkoutTemplate`, `WorkoutSession`, `ChatMessage`).
- **Repository Interfaces (`repository/`)**: Contracts for data operations (e.g., `WorkoutRepository`, `AiRepository`).
- **UI State**: `WorkoutUiState` and `ChatUiState` reside here.

### B. Data Layer (`com.kvrae.gainy.data`)
- **Implementations (`repository/`)**: `WorkoutRepositoryImpl` (JSON persistence) and `AiRepositoryImpl` (Gemini API).
- **Persistence**: kotlinx.serialization JSON stored through the `KeyValueStore` interface (`storage/`).
- **Remote (`remote/`)**: `GeminiApi`, a Ktor client for the Gemini REST `generateContent` endpoint.
- **DI (`di/AppContainer`)**: manual container created by each platform entry point.

### C. Presentation Layer (`com.kvrae.gainy.presentation`)
- **State Management**: UDF with ViewModels exposing `uiState`.
- **Screens**: Modularized screens (e.g., `DashboardScreen`, `WorkoutScreen`, `ChatScreen`).
- **AI Assistant**: `ChatScreen` uses **Gemini 2.5 Flash** via an API key.
- **Common**: Reusable components in `presentation/common/`.

## 4. Tech Stack & Best Practices
- **UI**: Compose Multiplatform with **Material 3**.
- **AI**: Gemini REST API through **Ktor** (OkHttp engine on Android, Darwin on iOS).
- **Navigation**: JetBrains Compose Navigation with a single `NavHost` (`ScreenNavigation.kt`).
- **ViewModels**: JetBrains lifecycle-viewmodel, created with `viewModel { }` in `App()`.
- **State**: `mutableStateOf` and `mutableStateMapOf` for reactive UI.
- **Kotlin**: Coroutines, Flows, and KTX extensions.

## 5. AI Assistant (Gemini) Integration
- **API Key**: Android reads `GEMINI_API_KEY` from `local.properties` (BuildConfig); iOS reads it from `iosApp/Configuration/Secrets.xcconfig` via Info.plist.
- **Prompting**: The full chat history is sent with each request for context-aware conversations.
- **Model**: `GeminiApi.DEFAULT_MODEL` (`gemini-2.5-flash`).

## 6. Development Guidelines
- **Adding Features**: Follow the Model -> Repository -> ViewModel -> UI flow.
- **UI Components**: Keep components small and reusable. Use Material 3 tokens.
- **Persistence**: Models are `@Serializable`; keep field names stable (or add defaults) so stored data still decodes.
