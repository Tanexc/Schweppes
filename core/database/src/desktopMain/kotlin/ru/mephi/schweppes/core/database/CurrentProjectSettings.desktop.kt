package ru.mephi.schweppes.core.database

import com.russhwolf.settings.PreferencesSettings
import com.russhwolf.settings.Settings
import org.koin.core.scope.Scope
import java.util.prefs.Preferences

actual fun Scope.createCurrentProjectSettings(): Settings {
    val preferences = Preferences.userRoot().node("ru.mephi.schweppes.current-project")
    return PreferencesSettings(preferences)
}
