package ru.mephi.schweppes.navigation

import androidx.compose.runtime.Composable
import com.arkivanov.decompose.ComponentContext
import ru.mephi.schweppes.core.navigation.Config
import ru.mephi.schweppes.core.navigation.getComponent
import ru.mephi.schweppes.feature.manual.ManualComponent
import ru.mephi.schweppes.feature.manual.ManualScreen
import ru.mephi.schweppes.feature.redactor.RedactorComponent
import ru.mephi.schweppes.feature.redactor.RedactorScreen
import ru.mephi.schweppes.feature.settings.SettingsComponent
import ru.mephi.schweppes.feature.settings.SettingsScreen
import ru.mephi.schweppes.feature.snepsworkbench.SnepsWorkbenchComponent
import ru.mephi.schweppes.feature.snepsworkbench.SnepsWorkbenchScreen

sealed interface Child {
    @Composable
    fun Content()

    data class Redactor(
        val component: RedactorComponent,
    ) : Child {
        @Composable
        override fun Content() = RedactorScreen(component)
    }

    data class Manual(
        val component: ManualComponent,
    ) : Child {
        @Composable
        override fun Content() = ManualScreen(component)
    }

    data class Settings(
        val component: SettingsComponent,
    ) : Child {
        @Composable
        override fun Content() = SettingsScreen(component)
    }

    data class SnepsWorkbench(
        val component: SnepsWorkbenchComponent,
    ) : Child {
        @Composable
        override fun Content() = SnepsWorkbenchScreen(component)
    }

    companion object {
        fun create(
            config: Config,
            context: ComponentContext,
            onNavigate: (Config) -> Unit,
            onBack: () -> Unit,
        ): Child = when (config) {
            Config.Redactor -> Redactor(getComponent(context, onNavigate, onBack))
            Config.Manual -> Manual(getComponent(context, onNavigate, onBack))
            Config.Settings -> Settings(getComponent(context, onNavigate, onBack))
            Config.SnepsWorkbench -> SnepsWorkbench(getComponent(context, onNavigate, onBack))
        }
    }
}
