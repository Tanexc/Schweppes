package ru.mephi.schweppes

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import ru.mephi.schweppes.di.initKoin
import ru.mephi.schweppes.navigation.RootComponent

fun main() {
    System.setProperty("apple.awt.application.name", "Schweppes")

    initKoin()

    val lifecycle = LifecycleRegistry()
    val rootComponent = RootComponent(DefaultComponentContext(lifecycle))

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Schweppes",
        ) {
            App(rootComponent)
        }
    }
}
