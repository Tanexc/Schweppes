package ru.mephi.schweppes.feature.manual

import com.arkivanov.decompose.ComponentContext
import ru.mephi.schweppes.core.navigation.BaseComponent
import ru.mephi.schweppes.core.navigation.Config

class ManualComponent(
    componentContext: ComponentContext,
    onNavigate: (Config) -> Unit,
    onBack: () -> Unit,
) : BaseComponent(componentContext, onNavigate, onBack)
