package mihon.core.migration.migrations

import tachiyomi.core.common.preference.PreferenceStore

fun replacePreferences(
    preferenceStore: PreferenceStore,
    filterPredicate: (Map.Entry<String, Any?>) -> Boolean,
    newKey: (String) -> String,
) {
    val existing = preferenceStore.getAll()
    existing.entries
        .filter(filterPredicate)
        .sortedBy { it.key }
        .forEach { (key, value) ->
            val destinationKey = newKey(key)
            // An identity mapping is a no-op, not a request to delete the key.
            if (destinationKey == key) return@forEach

            // Re-read after each migration so two legacy keys targeting one destination cannot
            // overwrite the first migrated value using a stale initial snapshot.
            val currentValues = preferenceStore.getAll()
            val destinationExists = destinationKey in currentValues
            val destinationValue = currentValues[destinationKey]
            val destinationTypeMatches = when (value) {
                is Int -> destinationValue is Int
                is Long -> destinationValue is Long
                is Float -> destinationValue is Float
                is String -> destinationValue is String
                is Boolean -> destinationValue is Boolean
                is Set<*> -> destinationValue is Set<*> && destinationValue.all { it is String }
                else -> false
            }

            // Preserve an existing destination. If it has an incompatible type, keep the
            // legacy value too rather than deleting the only recoverable copy.
            if (destinationExists && !destinationTypeMatches) return@forEach

            when (value) {
                is Int -> {
                    if (!destinationExists) preferenceStore.getInt(destinationKey).set(value)
                    preferenceStore.getInt(key).delete()
                }

                is Long -> {
                    if (!destinationExists) preferenceStore.getLong(destinationKey).set(value)
                    preferenceStore.getLong(key).delete()
                }

                is Float -> {
                    if (!destinationExists) preferenceStore.getFloat(destinationKey).set(value)
                    preferenceStore.getFloat(key).delete()
                }

                is String -> {
                    if (!destinationExists) preferenceStore.getString(destinationKey).set(value)
                    preferenceStore.getString(key).delete()
                }

                is Boolean -> {
                    if (!destinationExists) preferenceStore.getBoolean(destinationKey).set(value)
                    preferenceStore.getBoolean(key).delete()
                }

                is Set<*> -> {
                    val stringSet = value.filterIsInstance<String>()
                    if (stringSet.size != value.size) return@forEach
                    if (!destinationExists) preferenceStore.getStringSet(destinationKey).set(stringSet.toSet())
                    preferenceStore.getStringSet(key).delete()
                }
            }
        }
}
