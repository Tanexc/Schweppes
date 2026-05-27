package ru.mephi.schweppes.feature.redactor.di

import com.arkivanov.decompose.ComponentContext
import org.koin.dsl.module
import ru.mephi.schweppes.core.navigation.Config
import ru.mephi.schweppes.domain.repository.CurrentProjectRepository
import ru.mephi.schweppes.tool.sneps.DefaultSnepsTool

val redactorModule = module {
    includes(redactorPlatformModule)

    factory { (componentContext: ComponentContext, onNavigate: (Config) -> Unit, onBack: () -> Unit) ->
        RedactorComponent(
            componentContext = componentContext,
            onNavigate = onNavigate,
            onBack = onBack,
            currentProjectRepository = get<CurrentProjectRepository>(),
            fileSystem = get(),
            snepsTool = DefaultSnepsTool()
        )
    }
}
