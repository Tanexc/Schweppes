package ru.mephi.schweppes.navigation

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.bringToFront
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.router.stack.pop
import ru.mephi.schweppes.core.navigation.Config

class RootComponent(
    componentContext: ComponentContext,
) : ComponentContext by componentContext {
    private val navigation = StackNavigation<Config>()

    val childStack = childStack(
        source = navigation,
        serializer = Config.serializer(),
        initialConfiguration = Config.SnepsWorkbench,
        handleBackButton = true,
        childFactory = { config, context ->
            Child.create(
                config = config,
                context = context,
                onNavigate = ::onNavigate,
                onBack = ::onBack,
            )
        },
    )

    fun onNavigate(config: Config) {
        navigation.bringToFront(config)
    }

    fun onBack() {
        navigation.pop()
    }
}
