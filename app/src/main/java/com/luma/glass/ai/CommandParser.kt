package com.luma.glass.ai

/** Strict allowlist of launcher actions. Nothing outside this list can be produced. */
sealed interface LauncherAction {
    data class OpenApp(val name: String) : LauncherAction
    data class SetAccent(val argb: Int, val label: String) : LauncherAction
    data class SetIconSize(val dp: Int) : LauncherAction
    data class AdjustGlass(val delta: Float) : LauncherAction
    data object OpenSettings : LauncherAction
    data object ShowApps : LauncherAction
    data object Unknown : LauncherAction
}

object CommandParser {
    private val colors = mapOf(
        "blue" to 0xFF79A9FF.toInt(), "purple" to 0xFFB388FF.toInt(), "pink" to 0xFFFF5C93.toInt(),
        "gold" to 0xFFE0B84A.toInt(), "green" to 0xFF5CE08A.toInt(), "white" to 0xFFFFFFFF.toInt(),
    )

    fun parse(raw: String): List<LauncherAction> {
        val t = raw.trim().lowercase().trimEnd('.', '!')
        if (t.isEmpty()) return listOf(LauncherAction.Unknown)
        val out = mutableListOf<LauncherAction>()
        Regex("^(open|launch|start)\\s+(.+)$").find(t)?.let {
            return listOf(LauncherAction.OpenApp(it.groupValues[2].removePrefix("the ").trim()))
        }
        if ("icon size" in t) {
            val dp = when { "large" in t || "big" in t -> 68; "small" in t -> 46; "medium" in t || "default" in t -> 56; else -> null }
            if (dp != null) out += LauncherAction.SetIconSize(dp)
        }
        if ("glass" in t || "accent" in t) {
            colors.entries.firstOrNull { it.key in t }?.let { out += LauncherAction.SetAccent(it.value, it.key) }
            if ("darker" in t) out += LauncherAction.AdjustGlass(-0.1f)
            if ("lighter" in t || "clearer" in t) out += LauncherAction.AdjustGlass(0.1f)
        }
        if (t == "settings" || "open settings" in t) out += LauncherAction.OpenSettings
        if ("show my apps" in t || "show apps" in t) out += LauncherAction.ShowApps
        return out.ifEmpty { listOf(LauncherAction.Unknown) }
    }

    /** Human-readable preview shown to the user before anything is applied. */
    fun describe(a: LauncherAction): String = when (a) {
        is LauncherAction.OpenApp -> "Open app matching \"${a.name}\""
        is LauncherAction.SetAccent -> "Set accent to ${a.label}"
        is LauncherAction.SetIconSize -> "Set icon size to ${a.dp} dp"
        is LauncherAction.AdjustGlass -> if (a.delta < 0) "Make glass darker" else "Make glass lighter"
        LauncherAction.OpenSettings -> "Open settings"
        LauncherAction.ShowApps -> "Show app library"
        LauncherAction.Unknown -> "Sorry, I can't do that yet"
    }
}
