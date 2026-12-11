package org.the3deer.android.viewer.ui.dialogs

import java.util.Locale

/** Recognize architectural layer roots independently of the depth of an imported mesh. */
internal object LayerNames {
    fun layerIndex(path: List<String>): Int =
        path.indexOfFirst { it.startsWith("LAYER_", ignoreCase = true) && it.length > 6 }

    fun display(raw: String): String {
        val suffix = raw.drop(6).uppercase(Locale.ROOT)
        return when (suffix) {
            "ROOF_CEILING" -> "Roof / ceiling"
            "WINDOWS_REVEALS" -> "Windows / reveals"
            else -> suffix.lowercase(Locale.ROOT).replace('_', ' ')
                .replaceFirstChar { it.titlecase(Locale.ROOT) }
        }
    }
}
