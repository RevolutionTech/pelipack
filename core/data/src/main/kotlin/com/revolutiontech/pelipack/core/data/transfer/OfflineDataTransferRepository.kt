package com.revolutiontech.pelipack.core.data.transfer

import com.revolutiontech.pelipack.core.data.AppInfo
import com.revolutiontech.pelipack.core.data.repository.normalizedItem
import com.revolutiontech.pelipack.core.data.repository.normalizedName
import com.revolutiontech.pelipack.core.database.TransactionRunner
import com.revolutiontech.pelipack.core.database.dao.PackingListDao
import com.revolutiontech.pelipack.core.database.dao.TemplateDao
import com.revolutiontech.pelipack.core.database.model.ItemTypeCode
import com.revolutiontech.pelipack.core.database.model.ListItemEntity
import com.revolutiontech.pelipack.core.database.model.ListWithItems
import com.revolutiontech.pelipack.core.database.model.PackingListEntity
import com.revolutiontech.pelipack.core.database.model.QuantityKind
import com.revolutiontech.pelipack.core.database.model.TemplateEntity
import com.revolutiontech.pelipack.core.database.model.TemplateItemEntity
import com.revolutiontech.pelipack.core.database.model.TemplateWithItems
import com.revolutiontech.pelipack.core.model.QuantityLimits
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

/** Maps Room rows to and from [TransferFile] directly, so every stored field round-trips (S-7). */
internal class OfflineDataTransferRepository @Inject constructor(
    private val listDao: PackingListDao,
    private val templateDao: TemplateDao,
    private val transaction: TransactionRunner,
    private val clock: Clock,
    private val appInfo: AppInfo,
) : DataTransferRepository {
    override suspend fun export(): TransferFile = transaction {
        TransferFile(
            exportedAt = Instant.ofEpochMilli(clock.millis()).toString(),
            appVersion = appInfo.versionName,
            templates = templateDao.getAll().map { it.toTransfer() },
            lists = listDao.getAll().map { it.toTransfer() },
        )
    }

    override suspend fun import(file: TransferFile, mode: ImportMode): ImportResult = transaction {
        if (mode == ImportMode.Replace) {
            listDao.deleteAll()
            templateDao.deleteAll()
        }
        val now = clock.millis()
        // Added templates go after the existing ones, in the file's order (IE-D4).
        val firstPosition = templateDao.nextPosition()
        val templateIds = file.templates.mapIndexed { index, template ->
            val id = templateDao.insert(
                TemplateEntity(
                    name = template.name.normalizedName(),
                    position = firstPosition + index,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            templateDao.insertItems(template.items.toEntities(id))
            id
        }
        // Lists keep their own times, so they sort among existing lists by when they last changed (L-1).
        val listIds = file.lists.map { list ->
            val createdAt = list.createdAt.toEpochMilliOrNull() ?: now
            val dates = list.tripDates?.toEpochDays()
            val id = listDao.insertList(
                PackingListEntity(
                    name = list.name.normalizedName(),
                    createdAt = createdAt,
                    updatedAt = list.updatedAt.toEpochMilliOrNull() ?: createdAt,
                    archivedAt = list.archivedAt?.let { it.toEpochMilliOrNull() ?: now },
                    checkedExpanded = list.checkedSectionExpanded,
                    tripStart = dates?.first,
                    tripEnd = dates?.second,
                ),
            )
            listDao.insertItems(list.items.toEntities(id))
            id
        }
        ImportResult(listIds = listIds, templateIds = templateIds)
    }

    override suspend fun undoImport(result: ImportResult) = transaction {
        listDao.delete(result.listIds.toSet())
        templateDao.delete(result.templateIds.toSet())
    }
}

private fun TemplateWithItems.toTransfer() = TransferTemplate(
    name = template.name,
    items = items.sortedBy { it.position }.map { item ->
        TransferTemplateItem(
            text = item.text,
            type = item.type.toTransferType(),
            quantity = when (item.quantityKind) {
                QuantityKind.FIXED -> item.quantityValue?.let { TransferQuantityRule(count = it) }
                QuantityKind.PER_DAY -> item.quantityValue?.let { TransferQuantityRule(perDay = true, max = it) }
                else -> null
            },
        )
    },
)

private fun ListWithItems.toTransfer() = TransferList(
    name = list.name,
    // Global position order (ADR-0001): to-dos first, checked items where they return when unchecked.
    items = items.sortedBy { it.position }.map { item ->
        TransferListItem(
            text = item.text,
            type = item.type.toTransferType(),
            quantity = item.quantity,
            checked = item.isChecked,
        )
    },
    createdAt = Instant.ofEpochMilli(list.createdAt).toString(),
    updatedAt = Instant.ofEpochMilli(list.updatedAt).toString(),
    archivedAt = list.archivedAt?.let { Instant.ofEpochMilli(it).toString() },
    tripDates = list.tripStart?.let { start ->
        list.tripEnd?.let { end ->
            TransferTripDates(LocalDate.ofEpochDay(start).toString(), LocalDate.ofEpochDay(end).toString())
        }
    },
    checkedSectionExpanded = list.checkedExpanded,
)

/** The default, "pack", is left out of the file. */
private fun String.toTransferType(): String? = TransferType.TODO.takeIf { this == ItemTypeCode.TODO }

/** Anything but "todo" is a packing item (S-6). */
private fun String?.toItemTypeCode(): String =
    if (this.equals(TransferType.TODO, ignoreCase = true)) ItemTypeCode.TODO else ItemTypeCode.PACK

/**
 * Trims and cuts text, drops blank items, and puts to-dos first (TD-2; the stable sort keeps the
 * file's order within each type), so positions are dense and ordering invariants hold.
 */
@JvmName("listItemEntities")
private fun List<TransferListItem>.toEntities(listId: Long): List<ListItemEntity> =
    map { it.copy(text = it.text.normalizedItem()) }
        .filter { it.text.isNotEmpty() }
        .sortedBy { it.type.toItemTypeCode() != ItemTypeCode.TODO }
        .mapIndexed { index, item ->
            val type = item.type.toItemTypeCode()
            ListItemEntity(
                listId = listId,
                text = item.text,
                isChecked = item.checked,
                position = index,
                // To-dos have no quantity (TD-8); a value out of range becomes no quantity.
                quantity = item.quantity?.takeIf { type == ItemTypeCode.PACK && it in QuantityLimits.range },
                type = type,
            )
        }

@JvmName("templateItemEntities")
private fun List<TransferTemplateItem>.toEntities(templateId: Long): List<TemplateItemEntity> =
    map { it.copy(text = it.text.normalizedItem()) }
        .filter { it.text.isNotEmpty() }
        .sortedBy { it.type.toItemTypeCode() != ItemTypeCode.TODO }
        .mapIndexed { index, item ->
            val type = item.type.toItemTypeCode()
            val rule = item.quantity.takeIf { type == ItemTypeCode.PACK }?.toStored()
            TemplateItemEntity(
                templateId = templateId,
                text = item.text,
                position = index,
                quantityKind = rule?.first,
                quantityValue = rule?.second,
                type = type,
            )
        }

/** A rule the app can't use, such as a count of 0 or a per-day rule without a maximum, becomes no quantity. */
private fun TransferQuantityRule?.toStored(): Pair<String, Int>? = when {
    this == null -> null
    perDay -> max?.takeIf { it in QuantityLimits.range }?.let { QuantityKind.PER_DAY to it }
    else -> count?.takeIf { it in QuantityLimits.range }?.let { QuantityKind.FIXED to it }
}

private fun String?.toEpochMilliOrNull(): Long? =
    this?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() }

/** Half-readable or reversed dates become no dates, as when reading the database. */
private fun TransferTripDates.toEpochDays(): Pair<Long, Long>? {
    val startDay = runCatching { LocalDate.parse(start).toEpochDay() }.getOrNull() ?: return null
    val endDay = runCatching { LocalDate.parse(end).toEpochDay() }.getOrNull() ?: return null
    return (startDay to endDay).takeIf { endDay >= startDay }
}
