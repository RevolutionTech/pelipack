package com.revolutiontech.pelipack.core.ui

import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.platform.LocalResources

/**
 * Text that ViewModels can produce without holding a Context. Resolved in the UI. An argument that is
 * itself a [UiText] is resolved first, so one sentence can hold two counts ("4 lists and 5 templates").
 */
@Immutable
sealed interface UiText {
    data class Res(@param:StringRes val id: Int, val args: List<Any> = emptyList()) : UiText

    data class Plural(@param:PluralsRes val id: Int, val count: Int, val args: List<Any> = listOf(count)) : UiText

    // Resources only takes varargs; copying a handful of format arguments is negligible.
    @Suppress("SpreadOperator")
    fun resolve(resources: Resources): String = when (this) {
        is Res -> resources.getString(id, *args.resolved(resources))
        is Plural -> resources.getQuantityString(id, count, *args.resolved(resources))
    }
}

private fun List<Any>.resolved(resources: Resources): Array<Any> =
    map { if (it is UiText) it.resolve(resources) else it }.toTypedArray()

@Composable
fun UiText.asString(): String = resolve(LocalResources.current)
