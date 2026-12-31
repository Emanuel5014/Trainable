package com.emanuel5014.trainable.data.model

/**
 * The two skins of the app, with the same layout and measures. Ritmo: black or white pages and one full colour
 * that guides the action. Material: Google's tonal colours, as picked in the rest of the Themes section.
 */
enum class AppStyle(val id: Int) {
    Ritmo(0),
    Material(1);

    companion object {
        val Default = Ritmo
        fun fromId(id: Int?): AppStyle = entries.firstOrNull { it.id == id } ?: Default
    }
}

/**
 * Ritmo's colours: [accent] fills actions and tiles, [start] → [end] is the gradient of the logo. Monochrome has
 * its own ink instead (white on black, black on white) and Custom the three colours the user picked.
 */
enum class RitmoPalette(val id: Int, val accent: Int, val start: Int, val end: Int) {
    Monochrome(0, 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFF8E8E93.toInt()),
    Ocean(1, 0xFF4870FD.toInt(), 0xFF3D63FF.toInt(), 0xFF22D3EE.toInt()),
    Neon(2, 0xFF825FFE.toInt(), 0xFF7B4DFF.toInt(), 0xFFFF4FD8.toInt()),
    Sunset(3, 0xFFE57704.toInt(), 0xFFF23A1D.toInt(), 0xFFFFB21E.toInt()),
    Lime(4, 0xFF11AC4D.toInt(), 0xFF12C95B.toInt(), 0xFFC8F53C.toInt()),
    Coral(5, 0xFFEB519A.toInt(), 0xFFF5265F.toInt(), 0xFFFF9248.toInt()),
    Mint(6, 0xFF11A891.toInt(), 0xFF00C2A8.toInt(), 0xFF4FC3FF.toInt()),
    Custom(7, 0, 0, 0);

    companion object {
        val Default = Monochrome
        fun fromId(id: Int?): RitmoPalette = entries.firstOrNull { it.id == id } ?: Default
    }
}

/** The three colours of a custom Ritmo palette. */
data class RitmoCustom(val start: Int, val end: Int, val accent: Int) {
    fun encode(): String = ThemeSettings.encodeColors(listOf(start, end, accent))

    companion object {
        /** Where the editor starts from before anything is picked. */
        val Default = RitmoCustom(RitmoPalette.Ocean.start, RitmoPalette.Ocean.end, RitmoPalette.Ocean.accent)
        fun decode(text: String?): RitmoCustom? =
            ThemeSettings.decodeColors(text).takeIf { it.size == 3 }?.let { RitmoCustom(it[0], it[1], it[2]) }
    }
}

/** Colours of Ritmo kept by name, to go back to them after trying others. */
data class SavedRitmo(val name: String, val colors: RitmoCustom) {
    companion object {
        /** One per line: the three colours, then the name, last so it may hold anything but a newline. */
        fun encode(all: List<SavedRitmo>): String = all.joinToString("\n") { it.colors.encode() + "\t" + it.name.replace('\n', ' ') }
        fun decode(text: String?): List<SavedRitmo> = text?.lineSequence()?.mapNotNull { line ->
            val parts = line.split('\t', limit = 2)
            if (parts.size < 2) null else RitmoCustom.decode(parts[0])?.let { SavedRitmo(parts[1], it) }
        }?.toList() ?: emptyList()
    }
}
