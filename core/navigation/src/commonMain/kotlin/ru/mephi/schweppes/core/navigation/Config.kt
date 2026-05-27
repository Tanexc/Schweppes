package ru.mephi.schweppes.core.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface Config {
    @Serializable
    data object Redactor : Config

    @Serializable
    data object Manual : Config

    @Serializable
    data object Settings : Config

    companion object {
        val navEntries: List<Config> = listOf(Redactor, Manual, Settings)
    }
}
