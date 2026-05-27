package ru.mephi.schweppes.core.database

import com.russhwolf.settings.Settings
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

inline fun <reified T> Settings.jsonData(
    key: String? = null,
    defaultValue: T,
    json: Json = Json,
): ReadWriteProperty<Any?, T> = jsonData(
    defaultValue = defaultValue,
    serializer = serializer(),
    key = key,
    json = json,
)

fun <T> Settings.jsonData(
    defaultValue: T,
    serializer: KSerializer<T>,
    key: String? = null,
    json: Json = Json,
): ReadWriteProperty<Any?, T> =
    DataDelegate(
        settings = this,
        key = key,
        defaultValue = defaultValue,
        serializer = serializer,
        json = json,
    )

private class DataDelegate<T>(
    private val settings: Settings,
    private val key: String?,
    private val defaultValue: T,
    private val serializer: KSerializer<T>,
    private val json: Json,
) : ReadWriteProperty<Any?, T> {
    override fun getValue(
        thisRef: Any?,
        property: KProperty<*>,
    ): T {
        val data = settings.getStringOrNull(key ?: property.name) ?: return defaultValue

        return runCatching {
            json.decodeFromString(serializer, data)
        }.getOrDefault(defaultValue)
    }

    override fun setValue(
        thisRef: Any?,
        property: KProperty<*>,
        value: T,
    ) {
        val data = runCatching {
            json.encodeToString(serializer, value)
        }.getOrNull() ?: return

        settings.putString(key ?: property.name, data)
    }
}
