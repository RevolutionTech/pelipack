package com.packinglist.core.model

/** A reusable, ordered group of items. [position] is the template's place in template order. */
data class Template(val id: Long, val name: String, val position: Int, val items: List<TemplateItem>)

data class TemplateItem(val id: Long, val text: String, val position: Int)
