package com.revolutiontech.pelipack.feature.editor

/**
 * What a newline typed or pasted into an item does to it (E-11, E-12). The row and the ViewModel
 * both use this, so the text field and the saved item never disagree.
 *
 * - Enter mid-text or at the end: the item keeps the text before the cursor; the rest becomes a
 *   new item directly below, which gets the focus.
 * - Enter at the start of a non-empty item: the item keeps all its text and the cursor stays at its
 *   start; an empty item opens directly above, as in any text editor.
 * - A multi-line paste: the first line stays in the item; each further non-blank line becomes an
 *   item below.
 */
internal data class LineSplit(
    /** The text the edited item keeps. */
    val keptText: String,
    /** Texts of the items to create. */
    val newTexts: List<String>,
    /** True when the new items go above the edited item instead of below it. */
    val insertAbove: Boolean,
    /** True for a single Enter; false for a paste of several lines. */
    val isEnter: Boolean,
) {
    /** Where the cursor goes in the edited item, if it keeps the focus. */
    val keptCursor: Int get() = if (insertAbove) 0 else keptText.length

    companion object {
        fun of(text: String): LineSplit {
            val lines = text.split('\n')
            val isEnter = lines.size == 2
            return when {
                isEnter && lines[0].isBlank() && lines[1].isNotBlank() ->
                    LineSplit(keptText = lines[1], newTexts = listOf(""), insertAbove = true, isEnter = true)

                isEnter -> LineSplit(lines[0], listOf(lines[1]), insertAbove = false, isEnter = true)

                else -> LineSplit(
                    keptText = lines.first(),
                    newTexts = lines.drop(1).map { it.trim() }.filter { it.isNotEmpty() },
                    insertAbove = false,
                    isEnter = false,
                )
            }
        }
    }
}
