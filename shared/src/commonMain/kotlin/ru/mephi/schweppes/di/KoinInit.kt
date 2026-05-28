package ru.mephi.schweppes.di

import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration
import ru.mephi.schweppes.core.data.dataModule
import ru.mephi.schweppes.core.database.databaseModule
import ru.mephi.schweppes.feature.manual.manualModule
import ru.mephi.schweppes.feature.redactor.redactorModule
import ru.mephi.schweppes.feature.settings.settingsModule
import ru.mephi.schweppes.feature.snepsworkbench.snepsWorkbenchModule

fun initKoin(appDeclaration: KoinAppDeclaration = {}) {
    startKoin {
        appDeclaration()
        modules(
            databaseModule,
            dataModule,
            redactorModule,
            manualModule,
            settingsModule,
            snepsWorkbenchModule,
        )
    }
}
