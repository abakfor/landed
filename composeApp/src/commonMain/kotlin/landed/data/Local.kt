package landed.data

/**
 * The only three things this app needs from the platform it is running on.
 *
 * Everything else — the plan, the ladder, the letter rules, the guide, every screen — is shared
 * Kotlin. This file is the whole of the per-platform surface, which is the honest measure of how
 * much a Kotlin Multiplatform app can share.
 */
internal expect fun loadLocal(key: String): String?

internal expect fun saveLocal(key: String, value: String)

/** Today, as a day number. The app has no use for the time, so it does not ask for it. */
internal expect fun todayEpochDay(): Long
