package com.vermaakv.privacyguardian.data

/** What one app looked like at the last check, used to spot new installs and new permissions. */
data class AppSnap(val packageName: String, val versionCode: Long, val requested: Set<String>)

/** A permission an app update added since the last check. */
data class AddedAccess(val packageName: String, val added: List<PermInfo>)

data class Changes(val newApps: List<String>, val addedAccess: List<AddedAccess>) {
    val isEmpty: Boolean get() = newApps.isEmpty() && addedAccess.isEmpty()
}

/**
 * Saves the last check as plain text, one app per line: package TAB versionCode TAB permissions joined by
 * commas. Package and permission names never contain tabs or commas, so no escaping is needed.
 */
object Snapshot {
    private const val SEP = "\t"
    private const val FIELDS = 3

    fun encode(snaps: Collection<AppSnap>): String = snaps.sortedBy { it.packageName }.joinToString("\n") {
        it.packageName + SEP + it.versionCode + SEP + it.requested.sorted().joinToString(",")
    }

    /** Lines that are damaged are skipped and counted, so one bad line never loses the rest. */
    fun decode(text: String): Pair<Map<String, AppSnap>, Int> {
        var bad = 0
        val map = mutableMapOf<String, AppSnap>()
        text.lineSequence().filter { it.isNotBlank() }.forEach { line ->
            val parts = line.split(SEP)
            val version = parts.getOrNull(1)?.toLongOrNull()
            if (parts.size != FIELDS || parts[0].isBlank() || version == null) {
                bad++
            } else {
                val perms = parts[2].split(",").filter { it.isNotBlank() }.toSet()
                map[parts[0]] = AppSnap(parts[0], version, perms)
            }
        }
        return map to bad
    }

    fun of(app: AppRecord): AppSnap = AppSnap(app.packageName, app.versionCode, app.requestedNames)

    /**
     * New apps are those not in [old]. Added access lists only permissions from the catalogue that an
     * updated app now asks for and did not ask for before. An empty [old] means first run: nothing is "new".
     */
    fun diff(old: Map<String, AppSnap>, now: Collection<AppSnap>): Changes {
        if (old.isEmpty()) return Changes(emptyList(), emptyList())
        val newApps = now.filter { it.packageName !in old }.map { it.packageName }
        val added = now.mapNotNull { snap ->
            val before = old[snap.packageName] ?: return@mapNotNull null
            val extra = (snap.requested - before.requested).mapNotNull { PermissionCatalog.find(it) }
                .filter { it.group != PermGroup.NOTIFICATIONS }
            if (extra.isEmpty()) null else AddedAccess(snap.packageName, extra.sortedBy { it.group.ordinal })
        }
        return Changes(newApps, added)
    }
}
