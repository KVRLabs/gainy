# Gainy - AI & Developer Guide

This document serves as a guide for AI agents and developers to understand the project structure, architecture, and coding standards of **Gainy**, a local-first workout tracking application.

## 1. Project Overview
Gainy is designed to be a lightweight, privacy-focused training tracker. It emphasizes routines, workout sessions, notes, and Personal Record (PR) tracking.

## 2. Architecture: Clean Architecture + MVVM
The project follows a separation of concerns across three primary layers:

### A. Domain Layer (`com.kvrae.gainy.domain`)
- **Entities (`model/`)**: Pure Kotlin data classes (e.g., `WorkoutTemplate`, `WorkoutSession`, `ChatMessage`).
- **Repository Interfaces (`repository/`)**: Contracts for data operations (e.g., `WorkoutRepository`, `AiRepository`).
- **UI State**: `WorkoutUiState` and `ChatUiState` reside here.

### B. Data Layer (`com.kvrae.gainy.data`)
- **Implementations (`repository/`)**: `WorkoutRepositoryImpl` (JSON persistence) and `AiRepositoryImpl` (Google Gemini API).
- **Persistence**: Local JSON storage and Google AI SDK for Gemini integration.

### C. Presentation Layer (`com.kvrae.gainy.presentation`)
- **State Management**: UDF with ViewModels exposing `uiState`.
- **Screens**: Modularized screens (e.g., `DashboardScreen`, `WorkoutScreen`, `ChatScreen`).
- **AI Assistant**: `ChatScreen` uses **Google Gemini 1.5 Flash** via an API key.
- **Common**: Reusable components in `presentation/common/`.

## 3. Tech Stack & Best Practices
- **UI**: Jetpack Compose with **Material 3**.
- **AI**: **Google AI SDK** for Gemini integration.
- **Navigation**: Compose Navigation with a single `NavHost` in `WorkoutApp.kt`.
- **State**: `mutableStateOf` and `mutableStateMapOf` for reactive UI.
- **Kotlin**: Coroutines, Flows, and KTX extensions.

## 4. AI Assistant (Gemini) Integration
- **API Key**: Requires a valid Gemini API key in `AiRepositoryImpl.kt` or passed via `MainActivity.kt`.
- **Prompting**: Uses Gemini's chat history feature for context-aware conversations.
- **Model**: Defaulted to `gemini-1.5-flash` for low latency and high efficiency.

## 5. Development Guidelines
- **Adding Features**: Follow the Model -> Repository -> ViewModel -> UI flow.
- **UI Components**: Keep components small and reusable. Use Material 3 tokens.
- **Persistence**: Ensure JSON parsing is updated when changing data models.
