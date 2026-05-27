package ru.mephi.schweppes.core.navigation

import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform.getKoin

inline fun <reified T : BaseComponent> getComponent(vararg parameters: Any?): T =
    getKoin().get { parametersOf(*parameters) }
