package ru.mephi.schweppes.core.database

import com.russhwolf.settings.Settings
import org.koin.dsl.module

val databaseModule = module {
    single<Settings> { createCurrentProjectSettings() }
}
