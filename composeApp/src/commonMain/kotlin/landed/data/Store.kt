package landed.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import landed.model.HellosLog
import landed.model.JourneyProgress
import landed.model.Route

/**
 * What the app remembers, and the whole of it.
 *
 * It stays on the device. A person's visa route, the letters they cannot read and the fact that
 * saying hello to a cashier frightens them are not things to put on someone else's server.
 */
@Serializable
data class Saved(
    val route: Route? = null,
    val arrivalEpochDay: Long? = null,
    val journey: JourneyProgress = JourneyProgress(),
    val hellos: HellosLog = HellosLog(),
)

class Store(private val key: String = "landed.v1") {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun load(): Saved {
        val text = loadLocal(key) ?: return Saved()
        return try {
            json.decodeFromString<Saved>(text)
        } catch (unreadable: Exception) {
            // A half-written or older file must never stop the app opening.
            Saved()
        }
    }

    fun save(saved: Saved) {
        saveLocal(key, json.encodeToString(saved))
    }
}
