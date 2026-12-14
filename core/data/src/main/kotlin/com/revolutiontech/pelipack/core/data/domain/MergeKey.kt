package com.revolutiontech.pelipack.core.data.domain

import com.revolutiontech.pelipack.core.model.ItemType
import com.revolutiontech.pelipack.core.model.NewListItem
import com.revolutiontech.pelipack.core.model.Template
import java.util.Locale

private val Whitespace = Regex("\\s+")

/**
 * Key used to detect duplicate items when templates are combined (product spec N-7): text that
 * matches after trimming, collapsing inner whitespace and ignoring case is the same item.
 */
fun mergeKey(text: String): String = text.trim().replace(Whitespace, " ").lowercase(Locale.ROOT)

/**
 * The items of [templates] for a trip of [days] days, in order, with duplicates merged.
 *
 * Items are ordered by type (to-dos first), then template order, then each template's own order
 * (product spec TD-9). Each template rule becomes a number for the trip (Q-7). Duplicates are
 * merged per type (D-14): they keep the first occurrence's text and position (N-7) and the
 * largest quantity among them; any quantity beats none (Q-8). To-dos never have a quantity (TD-8).
 */
fun mergedItems(templates: List<Template>, days: Int): List<NewListItem> {
    val items = templates
        .flatMap { template -> template.items.sortedBy { it.position } }
        .filter { it.text.isNotBlank() }
    return ItemType.entries.flatMap { type ->
        val merged = LinkedHashMap<String, NewListItem>()
        items.filter { it.type == type }.forEach { item ->
            val quantity = item.quantity?.resolve(days)?.takeIf { type == ItemType.PACK }
            merged.merge(mergeKey(item.text), NewListItem(item.text, quantity, type)) { first, later ->
                first.copy(quantity = maxOfNullable(first.quantity, later.quantity))
            }
        }
        merged.values
    }
}

private fun maxOfNullable(a: Int?, b: Int?): Int? = when {
    a == null -> b
    b == null -> a
    else -> maxOf(a, b)
}
