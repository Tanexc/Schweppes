package ru.mephi.schweppes.core.navigation

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.doOnDestroy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

abstract class BaseComponent(
    componentContext: ComponentContext,
    val onNavigate: (Config) -> Unit,
    val onBack: () -> Unit,
) : ComponentContext by componentContext {
    val componentScope: CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Default).withLifecycle(lifecycle)
}

fun CoroutineScope.withLifecycle(lifecycle: com.arkivanov.essenty.lifecycle.Lifecycle): CoroutineScope {
    lifecycle.doOnDestroy(::cancel)
    return this
}
