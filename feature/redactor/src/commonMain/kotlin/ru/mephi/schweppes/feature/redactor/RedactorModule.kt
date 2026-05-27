package ru.mephi.schweppes.feature.redactor

import com.arkivanov.decompose.ComponentContext
import org.koin.dsl.module
import ru.mephi.schweppes.core.navigation.Config

val redactorModule = module {
    factory { (componentContext: ComponentContext, onNavigate: (Config) -> Unit, onBack: () -> Unit) ->
        RedactorComponent(componentContext, onNavigate, onBack)
    }
}
