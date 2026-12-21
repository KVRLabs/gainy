package com.kvrae.gainy

import androidx.compose.ui.window.ComposeUIViewController
import com.kvrae.gainy.data.local.createDatabase
import com.kvrae.gainy.data.storage.UserDefaultsStore
import com.kvrae.gainy.di.AppContainer
import com.kvrae.gainy.presentation.App
import com.kvrae.gainy.timer.IosRestTimerNotifier
import platform.UIKit.UIViewController

/** One container (and one database) per process. */
private var container: AppContainer? = null

private fun containerFor(geminiApiKey: String): AppContainer =
    container ?: AppContainer(
        database = createDatabase(),
        store = UserDefaultsStore(),
        geminiApiKey = geminiApiKey,
        restTimerNotifier = IosRestTimerNotifier(),
    ).also { container = it }

/** Called from Swift (`MainViewControllerKt.MainViewController(geminiApiKey:)`). */
fun MainViewController(geminiApiKey: String): UIViewController {
    val appContainer = containerFor(geminiApiKey)
    return ComposeUIViewController { App(appContainer) }
}
