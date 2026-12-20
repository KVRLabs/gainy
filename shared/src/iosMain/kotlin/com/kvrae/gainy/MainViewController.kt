package com.kvrae.gainy

import androidx.compose.ui.window.ComposeUIViewController
import com.kvrae.gainy.data.storage.UserDefaultsStore
import com.kvrae.gainy.di.AppContainer
import com.kvrae.gainy.presentation.App
import platform.UIKit.UIViewController

/** Called from Swift (`MainViewControllerKt.MainViewController(geminiApiKey:)`). */
fun MainViewController(geminiApiKey: String): UIViewController {
    val container = AppContainer(store = UserDefaultsStore(), geminiApiKey = geminiApiKey)
    return ComposeUIViewController { App(container) }
}
