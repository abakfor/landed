package landed.data

import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDate

private val folder: Path = Path.of(System.getProperty("user.home"), ".landed")

internal actual fun loadLocal(key: String): String? {
    val file = folder.resolve("$key.json")
    return if (Files.exists(file)) Files.readString(file) else null
}

internal actual fun saveLocal(key: String, value: String) {
    Files.createDirectories(folder)
    Files.writeString(folder.resolve("$key.json"), value)
}

internal actual fun todayEpochDay(): Long = LocalDate.now().toEpochDay()
