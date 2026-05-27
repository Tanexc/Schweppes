package ru.mephi.schweppes.core.data

import org.koin.core.context.loadKoinModules
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.mephi.schweppes.core.database.databaseModule
import ru.mephi.schweppes.domain.repository.CurrentProjectRepository

val dataModule = module {
    loadKoinModules(databaseModule)
    singleOf(::CurrentProjectRepositoryImpl) bind CurrentProjectRepository::class
}
