package com.packinglist.core.data.repository

import com.packinglist.core.model.ContentLimits

internal fun String.normalizedItem(): String = trim().take(ContentLimits.MAX_ITEM_LENGTH)

internal fun String.normalizedName(): String = trim().take(ContentLimits.MAX_NAME_LENGTH)
