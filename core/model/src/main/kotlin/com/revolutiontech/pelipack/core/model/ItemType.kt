package com.revolutiontech.pelipack.core.model

/**
 * What an item is (product spec §4.7). To-dos are things to do before leaving; they come before
 * packing items everywhere and have no quantity.
 */
enum class ItemType {
    TODO,
    PACK,
}
