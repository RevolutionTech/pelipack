package com.packinglist.core.data.domain

import com.packinglist.core.model.NewListItem
import com.packinglist.core.model.Template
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
 * Each template rule becomes a number for the trip (product spec Q-7). Duplicates keep the first
 * occurrence's text and position (N-7) and the largest quantity among them; any quantity beats
 * none (Q-8).
 */
fun mergedItems(templates: List<Template>, days: Int): List<NewListItem> {
    val merged = LinkedHashMap<String, NewListItem>()
    templates
        .flatMap { template -> template.items.sortedBy { it.position } }
        .filter { it.text.isNotBlank() }
        .forEach { item ->
            val quantity = item.quantity?.resolve(days)
            merged.merge(mergeKey(item.text), NewListItem(item.text, quantity)) { first, later ->
                first.copy(quantity = maxOfNullable(first.quantity, later.quantity))
            }
        }
    return merged.values.toList()
}

private fun maxOfNullable(a: Int?, b: Int?): Int? = when {
    a == null -> b
    b == null -> a
    else -> maxOf(a, b)
}
