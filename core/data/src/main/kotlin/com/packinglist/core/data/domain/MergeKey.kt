package com.packinglist.core.data.domain

import java.util.Locale

private val Whitespace = Regex("\\s+")

/**
 * Key used to detect duplicate items when templates are combined (product spec N-7): text that
 * matches after trimming, collapsing inner whitespace and ignoring case is the same item.
 */
fun mergeKey(text: String): String = text.trim().replace(Whitespace, " ").lowercase(Locale.ROOT)

/** The item texts of [templates], in order, with duplicates merged (first occurrence wins). */
fun mergedItemTexts(templates: List<com.packinglist.core.model.Template>): List<String> = templates
    .flatMap { template -> template.items.sortedBy { it.position }.map { it.text } }
    .filter { it.isNotBlank() }
    .distinctBy(::mergeKey)
