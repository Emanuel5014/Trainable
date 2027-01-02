package com.emanuel5014.trainable.ui.screens.settings.search

/**
 * The search of the Settings, without a screen: everything is read once into plain words ([SearchIndex]), so a typed
 * letter only compares strings.
 */
class SearchText(
    /** As it is written on its row. */
    val title: String,
    /** What else people call it, in the language in use and in English: words, in any order. */
    words: String = "",
    description: String? = null
) {
    internal val titleWords = wordsOf(title)
    internal val titleLine = lineOf(titleWords)
    internal val otherWords = wordsOf(words).map { it.text }.distinct()
    internal val descriptionWords = description?.let { text -> wordsOf(text).map { it.text }.distinct() }.orEmpty()
}

/** A found [item]; [marks] are the parts of its title that match what was typed. */
class SearchHit<T>(val item: T, val score: Int, val marks: List<IntRange>)

class SearchIndex<T>(private val entries: List<Pair<T, SearchText>>) {
    /** The best first; equal ones stay in the order of the index. Nothing typed finds nothing. */
    fun find(typed: String): List<SearchHit<T>> {
        val words = wordsOf(typed).filterNot { it.variant }.map { it.text }
        if (words.isEmpty()) return emptyList()
        // "colore dello sfondo": the small words help when they match and are forgiven when they do not
        val needed = words.filterNot { it in Fillers }.ifEmpty { words }
        val line = words.joinToString(" ")
        return entries.mapNotNull { (item, text) ->
            val score = score(text, needed, line)
            if (score == 0) null else SearchHit(item, score, marks(text, needed))
        }.sortedByDescending { it.score }
    }

    private fun score(text: SearchText, words: List<String>, line: String): Int {
        var sum = 0
        for (word in words) sum += wordScore(text, word).also { if (it == 0) return 0 }
        return when {
            text.titleLine == line -> TITLE
            text.titleLine.startsWith("$line ") -> TITLE_START + WHOLE
            text.titleLine.startsWith(line) -> TITLE_START
            else -> sum / words.size
        }
    }

    private fun wordScore(text: SearchText, word: String): Int {
        val typos = typosIn(word)
        val title = text.titleWords
        return when {
            title.any { it.text == word } -> TITLE_WHOLE
            title.any { it.text.startsWith(word) } -> TITLE_WORD
            // One letter is the start of too many things to look any further
            word.length < 2 -> 0
            word in text.otherWords -> OTHER_WORD + WHOLE
            text.otherWords.any { it.startsWith(word) } -> OTHER_WORD
            word.length >= INSIDE_FROM && title.any { word in it.text } -> TITLE_INSIDE
            typos > 0 && title.any { almost(word, it.text, typos) } -> TITLE_TYPO
            word.length >= OTHER_INSIDE_FROM && text.otherWords.any { word in it } -> OTHER_INSIDE
            typos > 0 && text.otherWords.any { almost(word, it, typos) } -> OTHER_TYPO
            word.length < INSIDE_FROM -> 0
            text.descriptionWords.any { it.startsWith(word) } -> DESCRIPTION
            // Half a word of a sentence says little: only from four letters
            word.length > INSIDE_FROM && text.descriptionWords.any { word in it } -> DESCRIPTION_INSIDE
            else -> 0
        }
    }

    private fun marks(text: SearchText, words: List<String>): List<IntRange> = words.flatMap { word ->
        val starts = text.titleWords.filter { it.text.startsWith(word) }
        when {
            starts.isNotEmpty() -> starts.map { it.part(0, word.length) }
            word.length < INSIDE_FROM -> emptyList()
            else -> text.titleWords.filter { word in it.text }.map { it.part(it.text.indexOf(word), word.length) }.ifEmpty {
                val typos = typosIn(word)
                if (typos == 0) emptyList()
                else text.titleWords.filter { almost(word, it.text, typos) }.map { it.part(0, it.text.length) }
            }
        }
    }.merged()

    private companion object {
        const val TITLE = 1000
        const val TITLE_START = 900

        /** A whole word anywhere in the title says more than a title that only starts like it ("rest" is not "restore"). */
        const val TITLE_WHOLE = 905
        const val TITLE_WORD = 800
        const val OTHER_WORD = 700
        const val TITLE_INSIDE = 600
        const val TITLE_TYPO = 580
        const val OTHER_INSIDE = 500
        const val OTHER_TYPO = 480
        const val DESCRIPTION = 200
        const val DESCRIPTION_INSIDE = 150

        /** A word typed to its end is worth a little more than the start of a longer one. */
        const val WHOLE = 10
        const val INSIDE_FROM = 3

        /** What lights up in a title explains itself; inside another name a short word is only chance ("tag" in "vantaggio"). */
        const val OTHER_INSIDE_FROM = 5
    }
}

/** A word as it is compared, and where each of its letters comes from in the text it was written in. */
internal class SearchWord(
    val text: String,
    private val from: IntArray,
    /** Another way to write a word that is already there ("uebungen", "autobackup"). */
    val variant: Boolean = false
) {
    fun part(start: Int, length: Int): IntRange = from[start]..from[start + length - 1]
}

private fun lineOf(words: List<SearchWord>) = words.filterNot { it.variant }.joinToString(" ") { it.text }

/** The words of [text] in lower case, without accents or signs. */
internal fun wordsOf(text: String): List<SearchWord> {
    val found = mutableListOf<SearchWord>()
    val plain = Letters()
    // With "ae" for "ä", as German is typed on a keyboard without it
    val spelled = Letters()
    // Two words with a line between them are also typed as one: "Wi-Fi", "Auto-backup"
    val joined = Letters()
    var parts = 0
    fun endWord(join: Boolean) {
        if (!plain.isEmpty()) {
            found += plain.word(false)
            if (spelled.text != plain.text) found += spelled.word(true)
            joined += plain
            parts++
            plain.clear()
            spelled.clear()
        }
        if (join) return
        if (parts > 1) found += joined.word(true)
        joined.clear()
        parts = 0
    }
    text.forEachIndexed { index, char ->
        when {
            // The dot or the accent of the letter before, written as a sign of its own
            char in '\u0300'..'\u036F' -> Unit
            !char.isLetterOrDigit() -> endWord(join = char == '-' && !plain.isEmpty())
            else -> {
                plain.add(plainOf(char), index)
                spelled.add(Umlauts[char.lowercaseChar()] ?: plainOf(char), index)
            }
        }
    }
    endWord(join = false)
    return found
}

private class Letters {
    private val letters = StringBuilder()
    private val from = mutableListOf<Int>()
    val text: String get() = letters.toString()
    fun isEmpty() = letters.isEmpty()
    fun add(written: String, index: Int) = written.forEach { letters.append(it); from += index }
    operator fun plusAssign(other: Letters) { letters.append(other.text); from += other.from }
    fun word(variant: Boolean) = SearchWord(text, from.toIntArray(), variant)
    fun clear() { letters.clear(); from.clear() }
}

private val Umlauts = mapOf('ä' to "ae", 'ö' to "oe", 'ü' to "ue")

private const val Accented = "àáâãäåąăçćčďðèéêëęěğìíîïıįñńňòóôõöøőřśšşșťțùúûüůűýÿžźżł"
private const val Unaccented = "aaaaaaaacccddeeeeeegiiiiiinnnooooooorssssttuuuuuuyyzzzl"

/** One letter in lower case and without its accent. The two i of Turkish are the same letter here. */
private fun plainOf(char: Char): String {
    if (char == 'İ') return "i"
    val small = char.lowercaseChar()
    if (small < '\u0080') return small.toString()
    return when (small) {
        'ß' -> "ss"
        'æ' -> "ae"
        'œ' -> "oe"
        else -> Accented.indexOf(small).let { if (it < 0) small else Unaccented[it] }.toString()
    }
}

/** The mistakes forgiven in a typed word: none in a short one, where a letter makes another word. */
private fun typosIn(word: String) = when {
    word.length < 4 || word.any { it.isDigit() } -> 0
    word.length < 8 -> 1
    else -> 2
}

/**
 * True when [typed] is [word], or its start while it is still being typed, but for [typos] letters wrong, missing, in
 * excess or swapped with the next one.
 */
private fun almost(typed: String, word: String, typos: Int): Boolean {
    if (word.length < typed.length - typos || word.length < 3) return false
    // A short word that starts with another letter is another word ("voto" is not "foto")
    if (typed.length < 6 && typed[0] != word[0] && !(typed[0] == word[1] && typed[1] == word[0])) return false
    val width = minOf(word.length, typed.length + typos)
    var beforeLast = IntArray(width + 1)
    var last = IntArray(width + 1) { it }
    var row = IntArray(width + 1)
    for (i in 1..typed.length) {
        row[0] = i
        var least = i
        for (j in 1..width) {
            val same = typed[i - 1] == word[j - 1]
            var cost = minOf(last[j] + 1, row[j - 1] + 1, last[j - 1] + if (same) 0 else 1)
            if (i > 1 && j > 1 && typed[i - 1] == word[j - 2] && typed[i - 2] == word[j - 1]) cost = minOf(cost, beforeLast[j - 2] + 1)
            row[j] = cost
            least = minOf(least, cost)
        }
        // A swap reaches back two rows, so one row over the limit does not end it yet
        if (least > typos + 1) return false
        val free = beforeLast
        beforeLast = last
        last = row
        row = free
    }
    // Against the start of a longer word only when enough is typed ("note" is not "noti…"), and never a shorter start than that
    return (1..width).any { last[it] <= typos && (it == word.length || typed.length >= 6 && it >= typed.length) }
}

/** The ranges in order, the ones that touch as one. */
private fun List<IntRange>.merged(): List<IntRange> {
    val out = mutableListOf<IntRange>()
    for (range in sortedBy { it.first }) {
        val before = out.lastOrNull()
        if (before != null && range.first <= before.last + 1) out[out.lastIndex] = before.first..maxOf(before.last, range.last)
        else out += range
    }
    return out
}

/** Articles and the like of the seven languages: typed inside a longer search they ask for nothing. */
private val Fillers = setOf(
    // The "s" of "what's"
    "the", "of", "to", "for", "in", "on", "my", "and", "a", "an", "with", "s",
    "il", "lo", "la", "le", "gli", "i", "l", "un", "una", "uno", "di", "del", "dello", "della", "dei", "degli", "delle", "dell", "da",
    "per", "con", "e", "al", "alla", "nel", "nella", "su", "sul", "mio", "mia",
    "der", "die", "das", "den", "dem", "des", "ein", "eine", "und", "fur", "mit", "von", "im", "am", "zu",
    "el", "los", "las", "de", "y", "en", "para", "mi",
    "les", "du", "d", "et", "pour", "une", "sur", "avec", "mon", "ma",
    "o", "os", "as", "do", "dos", "em", "no", "na", "meu", "minha", "com",
    "ve", "icin", "ile", "bir"
)
