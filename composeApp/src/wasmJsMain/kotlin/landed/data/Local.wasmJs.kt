@file:OptIn(ExperimentalWasmJsInterop::class)

package landed.data

import kotlin.js.ExperimentalWasmJsInterop

private fun readItem(key: String): String? = js("window.localStorage.getItem(key)")

private fun writeItem(key: String, value: String) { js("window.localStorage.setItem(key, value)") }

private fun epochMillis(): Double = js("Date.now()")

private fun timezoneOffsetMinutes(): Double = js("new Date().getTimezoneOffset()")

internal actual fun loadLocal(key: String): String? = readItem(key)

internal actual fun saveLocal(key: String, value: String) = writeItem(key, value)

/** The browser's own idea of today, shifted into local time before the day is taken from it. */
internal actual fun todayEpochDay(): Long {
    val localMillis = epochMillis() - timezoneOffsetMinutes() * 60_000.0
    return (localMillis / 86_400_000.0).toLong()
}
