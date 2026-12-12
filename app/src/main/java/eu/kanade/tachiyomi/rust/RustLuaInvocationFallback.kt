package eu.kanade.tachiyomi.rust

import androidx.annotation.VisibleForTesting

/** Pure Kotlin parser for player Lua callback invocations. */
internal object RustLuaInvocationFallback {
    internal fun parseLuaInvocationKotlin(property: String, value: String): Array<String> {
        val data = value.removePrefix("\"").removeSuffix("\"")
        if (data.isEmpty()) return arrayOf("0")
        return when (property.substringAfterLast('/')) {
            "show_text" -> arrayOf("1", data)
            "toggle_ui" -> arrayOf("2", data)
            "show_panel" -> arrayOf("3", data)
            "set_button_title" -> arrayOf("4", data)
            "reset_button_title" -> arrayOf("5")
            "switch_episode" -> arrayOf("6", data)
            "launch_int_picker" -> {
                val p = data.split('|')
                if (p.size == 6 && p[2].toIntOrNull() != null && p[3].toIntOrNull() != null && p[4].toIntOrNull() != null) {
                    arrayOf("7", p[0], p[1], p[2], p[3], p[4], p[5])
                } else {
                    arrayOf("0")
                }
            }
            "pause" -> arrayOf("8", data)
            "seek_to_with_text" -> {
                val p = data.split('|', limit = 2)
                if (p.size == 2 && p[0].trim().toIntOrNull() != null) arrayOf("9", p[0].trim(), p[1]) else arrayOf("0")
            }
            "seek_by_with_text" -> {
                val p = data.split('|', limit = 2)
                if (p.size == 2 && p[0].trim().toIntOrNull() != null) arrayOf("10", p[0].trim(), p[1]) else arrayOf("0")
            }
            "seek_by" -> if (data.trim().toIntOrNull() != null) arrayOf("11", data.trim()) else arrayOf("0")
            "seek_to" -> if (data.trim().toIntOrNull() != null) arrayOf("12", data.trim()) else arrayOf("0")
            "toggle_button" -> arrayOf("13", data)
            "software_keyboard" -> arrayOf("14", data)
            "show_seek_text" -> arrayOf("15", data)
            else -> arrayOf("0")
        }
    }
}
