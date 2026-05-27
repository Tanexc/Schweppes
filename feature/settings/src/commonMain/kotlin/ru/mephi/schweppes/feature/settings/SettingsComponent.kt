package ru.mephi.schweppes.feature.settings

import com.arkivanov.decompose.ComponentContext
import ru.mephi.schweppes.core.navigation.BaseComponent
import ru.mephi.schweppes.core.navigation.Config

class SettingsComponent(
    componentContext: ComponentContext,
    onNavigate: (Config) -> Unit,
    onBack: () -> Unit,
) : BaseComponent(componentContext, onNavigate, onBack)
