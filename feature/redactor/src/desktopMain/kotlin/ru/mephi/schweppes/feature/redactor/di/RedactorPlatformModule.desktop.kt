package ru.mephi.schweppes.feature.redactor.di

import org.koin.dsl.module
import ru.mephi.schweppes.feature.redactor.data.DesktopRedactorFileSystem
import ru.mephi.schweppes.feature.redactor.data.RedactorFileSystem

actual val redactorPlatformModule = module {
    single<RedactorFileSystem> { DesktopRedactorFileSystem() }
}
