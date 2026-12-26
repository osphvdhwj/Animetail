package mihon.core.migration.migrations

import tachiyomi.core.common.preference.PreferenceStore

@Suppress("UNCHECKED_CAST")
fun replacePreferences(
    preferenceStore: PreferenceStore,
    filterPredicate: (Map.Entry<String, Any?>) -> Boolean,
    newKey: (String) -> String,
) {
    val existing = preferenceStore.getAll()
    existing.entries
        .filter(filterPredicate)
        .forEach { (key, value) ->
            val destinationKey = newKey(key)
            val destinationExists = destinationKey in existing
            val destinationValue = existing[destinationKey]
            val destinationTypeMatches = when (value) {
                is Int -> destinationValue is Int
                is Long -> destinationValue is Long
                is Float -> destinationValue is Float
                is String -> destinationValue is String
                is Boolean -> destinationValue is Boolean
                is Set<*> -> destinationValue is Set<*>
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

                is Set<*> -> (value as? Set<String>)?.let {
                    if (!destinationExists) preferenceStore.getStringSet(destinationKey).set(value)
                    preferenceStore.getStringSet(key).delete()
                }
            }
        }
}
