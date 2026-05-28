package ru.mephi.schweppes.feature.snepsworkbench

import com.arkivanov.decompose.ComponentContext
import org.koin.dsl.module
import ru.mephi.schweppes.core.navigation.Config

val snepsWorkbenchModule = module {
    factory { (componentContext: ComponentContext, onNavigate: (Config) -> Unit, onBack: () -> Unit) ->
        SnepsWorkbenchComponent(componentContext, onNavigate, onBack)
    }
}
