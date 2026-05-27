package ru.mephi.schweppes.core.database

import com.russhwolf.settings.Settings
import org.koin.core.scope.Scope

expect fun Scope.createCurrentProjectSettings(): Settings