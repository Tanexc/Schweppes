package ru.mephi.schweppes

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import ru.mephi.schweppes.navigation.RootComponent
import ru.mephi.schweppes.theme.SchweppesTheme

@Composable
fun App(rootComponent: RootComponent) {
    SchweppesTheme {
        val childStack = rootComponent.childStack.subscribeAsState()

        Children(
            modifier = Modifier.fillMaxSize(),
            stack = childStack.value,
            content = { child -> child.instance.Content() },
        )
    }
}
