package ru.mephi.schweppes.feature.manual

import com.arkivanov.decompose.ComponentContext
import org.koin.dsl.module
import ru.mephi.schweppes.core.navigation.Config

val manualModule = module {
    factory { (componentContext: ComponentContext, onNavigate: (Config) -> Unit, onBack: () -> Unit) ->
        ManualComponent(componentContext, onNavigate, onBack)
    }
}
