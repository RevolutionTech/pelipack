package com.revolutiontech.pelipack.core.model

/** A reusable, ordered group of items. [position] is the template's place in template order. */
data class Template(val id: Long, val name: String, val position: Int, val items: List<TemplateItem>)

/** An item to add to a new template. */
data class NewTemplateItem(val text: String, val quantity: QuantityRule? = null, val type: ItemType = ItemType.PACK)

data class TemplateItem(
    val id: Long,
    val text: String,
    val position: Int,
    /** Null when the item has no quantity (product spec Q-1, QD-4). Always null for to-dos (TD-8). */
    val quantity: QuantityRule? = null,
    val type: ItemType = ItemType.PACK,
)
