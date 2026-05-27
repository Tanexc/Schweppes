package ru.mephi.schweppes.feature.redactor

import com.arkivanov.decompose.ComponentContext
import ru.mephi.schweppes.core.navigation.BaseComponent
import ru.mephi.schweppes.core.navigation.Config

class RedactorComponent(
    componentContext: ComponentContext,
    onNavigate: (Config) -> Unit,
    onBack: () -> Unit,
) : BaseComponent(componentContext, onNavigate, onBack)
