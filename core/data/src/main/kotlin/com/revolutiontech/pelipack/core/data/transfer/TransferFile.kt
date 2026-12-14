package com.revolutiontech.pelipack.core.data.transfer

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

/**
 * The export file (technical spec §6.6), version [TransferFile.FORMAT_VERSION]. These classes mirror
 * the JSON exactly and are separate from the domain models and Room entities, so the file format
 * stays stable when the database changes (ADR-0008). Order is array order. Values the app can't use
 * are fixed on import, not here (product spec S-6), so most fields are plain text or optional.
 */
// EncodeDefault is experimental but stable in practice; the golden-file test would catch a change.
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class TransferFile(
    // Always written, although they are defaults: they identify the file.
    @EncodeDefault val format: String = FORMAT,
    @EncodeDefault val formatVersion: Int = FORMAT_VERSION,
    val exportedAt: String? = null,
    val appVersion: String? = null,
    val templates: List<TransferTemplate> = emptyList(),
    val lists: List<TransferList> = emptyList(),
) {
    /** What the import dialog shows (product spec S-3). */
    val summary: TransferSummary
        get() = TransferSummary(
            activeLists = lists.count { it.archivedAt == null },
            archivedLists = lists.count { it.archivedAt != null },
            templates = templates.size,
        )

    companion object {
        const val FORMAT = "pelipack"

        /** Bumped only for changes older apps can't read safely; adding an optional field doesn't bump it. */
        const val FORMAT_VERSION = 1
    }
}

data class TransferSummary(val activeLists: Int, val archivedLists: Int, val templates: Int) {
    val lists: Int get() = activeLists + archivedLists
}

@Serializable
data class TransferTemplate(val name: String, val items: List<TransferTemplateItem>)

/** [type] is "todo" or "pack" (the default, omitted). */
@Serializable
data class TransferTemplateItem(val text: String, val type: String? = null, val quantity: TransferQuantityRule? = null)

/** `{"count": 3}` for a fixed quantity, or `{"perDay": true, "max": 7}` for 1 per day up to max. */
@Serializable
data class TransferQuantityRule(val count: Int? = null, val perDay: Boolean = false, val max: Int? = null)

/** Times are ISO 8601 instants; a list with [archivedAt] is archived. */
@Serializable
data class TransferList(
    val name: String,
    val items: List<TransferListItem>,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val archivedAt: String? = null,
    val tripDates: TransferTripDates? = null,
    val checkedSectionExpanded: Boolean = true,
)

/** ISO 8601 dates, such as "2027-06-11". */
@Serializable
data class TransferTripDates(val start: String, val end: String)

@Serializable
data class TransferListItem(
    val text: String,
    val type: String? = null,
    val quantity: Int? = null,
    val checked: Boolean = false,
)

internal object TransferType {
    const val TODO = "todo"
}
