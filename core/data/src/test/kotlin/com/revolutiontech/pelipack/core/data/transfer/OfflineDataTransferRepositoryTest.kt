package com.revolutiontech.pelipack.core.data.transfer

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.revolutiontech.pelipack.core.data.AppInfo
import com.revolutiontech.pelipack.core.data.repository.OfflinePackingListRepository
import com.revolutiontech.pelipack.core.data.repository.OfflineTemplateRepository
import com.revolutiontech.pelipack.core.database.PelipackDatabase
import com.revolutiontech.pelipack.core.database.TransactionRunner
import com.revolutiontech.pelipack.core.database.dao.TemplateDao
import com.revolutiontech.pelipack.core.database.model.TemplateItemEntity
import com.revolutiontech.pelipack.core.model.ContentLimits
import com.revolutiontech.pelipack.core.model.ItemType
import com.revolutiontech.pelipack.core.model.NewListItem
import com.revolutiontech.pelipack.core.model.NewTemplateItem
import com.revolutiontech.pelipack.core.model.QuantityRule
import com.revolutiontech.pelipack.core.model.TripDates
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OfflineDataTransferRepositoryTest {
    private lateinit var database: PelipackDatabase
    private lateinit var lists: OfflinePackingListRepository
    private lateinit var templates: OfflineTemplateRepository
    private lateinit var transfer: OfflineDataTransferRepository

    private val now = Instant.parse("2026-12-14T10:00:00Z")
    private val transaction =
        object : TransactionRunner {
            override suspend fun <T> invoke(block: suspend () -> T): T = database.withTransaction { block() }
        }
    private val appInfo = object : AppInfo {
        override val versionName = "9.9.9"
    }

    @Before
    fun setUp() {
        database =
            Room
                .inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext<Context>(),
                    PelipackDatabase::class.java,
                )
                .allowMainThreadQueries()
                .build()
        val clock = Clock.fixed(now, ZoneOffset.UTC)
        lists = OfflinePackingListRepository(database.packingListDao(), transaction, clock)
        templates = OfflineTemplateRepository(database.templateDao(), transaction, clock)
        transfer =
            OfflineDataTransferRepository(
                database.packingListDao(),
                database.templateDao(),
                transaction,
                clock,
                appInfo,
            )
    }

    @After
    fun tearDown() = database.close()

    /** Every field the app stores, in awkward combinations. */
    private suspend fun createEverything() {
        templates.createWithItems(
            "Essentials",
            listOf(
                NewTemplateItem("Charge devices", type = ItemType.TODO),
                NewTemplateItem("Socks", QuantityRule.PerDay(7)),
                NewTemplateItem("Charger", QuantityRule.Fixed(2)),
                NewTemplateItem("Phone"),
            ),
        )
        templates.create("Empty")
        val lisbon = lists.createList(
            "Lisbon",
            listOf(
                NewListItem("Book taxi", type = ItemType.TODO),
                NewListItem("Socks", 2),
                NewListItem("Hat"),
                NewListItem("Passport"),
            ),
            TripDates(LocalDate.of(2027, 6, 11), LocalDate.of(2027, 6, 13)),
        )
        val items = lists.getList(lisbon)!!.items
        lists.setChecked(items.first { it.text == "Book taxi" }.id, true)
        lists.setChecked(items.first { it.text == "Hat" }.id, true)
        lists.setCheckedSectionExpanded(lisbon, false)
        val ski = lists.createList("Ski week", listOf("Gloves"))
        lists.setArchived(setOf(ski), archived = true)
    }

    @Test
    fun `S2 export writes every field in order`() = runTest {
        createEverything()

        val file = transfer.export()

        assertThat(file.format).isEqualTo("pelipack")
        assertThat(file.appVersion).isEqualTo("9.9.9")
        assertThat(file.exportedAt).isEqualTo("2026-12-14T10:00:00Z")
        assertThat(file.templates.map { it.name }).containsExactly("Essentials", "Empty").inOrder()
        assertThat(file.templates.first().items).containsExactly(
            TransferTemplateItem("Charge devices", type = "todo"),
            TransferTemplateItem("Socks", quantity = TransferQuantityRule(perDay = true, max = 7)),
            TransferTemplateItem("Charger", quantity = TransferQuantityRule(count = 2)),
            TransferTemplateItem("Phone"),
        ).inOrder()
        val lisbon = file.lists.first { it.name == "Lisbon" }
        assertThat(lisbon.items).containsExactly(
            TransferListItem("Book taxi", type = "todo", checked = true),
            TransferListItem("Socks", quantity = 2),
            TransferListItem("Hat", checked = true),
            TransferListItem("Passport"),
        ).inOrder()
        assertThat(lisbon.tripDates).isEqualTo(TransferTripDates("2027-06-11", "2027-06-13"))
        assertThat(lisbon.checkedSectionExpanded).isFalse()
        assertThat(lisbon.archivedAt).isNull()
        assertThat(file.lists.first { it.name == "Ski week" }.archivedAt).isEqualTo("2026-12-14T10:00:00Z")
        assertThat(file.summary).isEqualTo(TransferSummary(activeLists = 1, archivedLists = 1, templates = 2))
    }

    @Test
    fun `S7 export then Replace import gives back the same lists and templates`() = runTest {
        createEverything()
        val before = transfer.export()
        // Replace really replaces: this list and template must be gone afterwards.
        lists.createList("Delete me", listOf("x"))
        templates.create("Delete me too")

        transfer.import(before, ImportMode.Replace)

        assertThat(transfer.export()).isEqualTo(before)
        val active = lists.observeActiveSummaries().first().single()
        assertThat(active.name).isEqualTo("Lisbon")
        assertThat(active.checkedCount).isEqualTo(2)
        assertThat(lists.observeArchivedSummaries().first().single().name).isEqualTo("Ski week")
    }

    @Test
    fun `S4 Add keeps existing data, appends templates and can be undone exactly`() = runTest {
        createEverything()
        val file = transfer.export()

        val first = transfer.import(file, ImportMode.Add)
        val second = transfer.import(file, ImportMode.Add)

        assertThat(templates.getTemplates().map { it.name })
            .containsExactly("Essentials", "Empty", "Essentials", "Empty", "Essentials", "Empty").inOrder()
        assertThat(transfer.export().lists).hasSize(6)

        transfer.undoImport(second)

        assertThat(templates.getTemplates().map { it.name })
            .containsExactly("Essentials", "Empty", "Essentials", "Empty").inOrder()
        assertThat(transfer.export().lists.map { it.name }).containsExactly("Lisbon", "Ski week", "Lisbon", "Ski week")
        assertThat(first.listIds).hasSize(2)
        assertThat(first.templateIds).hasSize(2)
    }

    @Test
    fun `S6 values the app can't use are fixed`() = runTest {
        val longText = "a".repeat(ContentLimits.MAX_ITEM_LENGTH + 50)
        val file = TransferFile(
            templates = listOf(
                TransferTemplate(
                    "  T  ",
                    listOf(
                        TransferTemplateItem("Fixed 0", quantity = TransferQuantityRule(count = 0)),
                        TransferTemplateItem("Per day, no max", quantity = TransferQuantityRule(perDay = true)),
                        TransferTemplateItem(
                            "To-do with a rule",
                            type = "TODO",
                            quantity = TransferQuantityRule(count = 3),
                        ),
                        TransferTemplateItem("Odd type", type = "gift"),
                    ),
                ),
            ),
            lists = listOf(
                TransferList(
                    name = "x".repeat(ContentLimits.MAX_NAME_LENGTH + 5),
                    createdAt = "yesterday",
                    archivedAt = "not a date",
                    tripDates = TransferTripDates("2027-06-13", "2027-06-11"),
                    items = listOf(
                        TransferListItem("Packed first"),
                        TransferListItem("   "),
                        TransferListItem(longText, quantity = 500),
                        TransferListItem("To-do last", type = "todo", quantity = 2),
                    ),
                ),
            ),
        )

        transfer.import(file, ImportMode.Replace)
        val result = transfer.export()

        assertThat(result.templates.single().name).isEqualTo("T")
        assertThat(result.templates.single().items).containsExactly(
            TransferTemplateItem("To-do with a rule", type = "todo"),
            TransferTemplateItem("Fixed 0"),
            TransferTemplateItem("Per day, no max"),
            TransferTemplateItem("Odd type"),
        ).inOrder()
        val list = result.lists.single()
        assertThat(list.name).hasLength(ContentLimits.MAX_NAME_LENGTH)
        // Unreadable times fall back to the import time; reversed dates become no dates.
        assertThat(list.createdAt).isEqualTo("2026-12-14T10:00:00Z")
        assertThat(list.archivedAt).isEqualTo("2026-12-14T10:00:00Z")
        assertThat(list.tripDates).isNull()
        // Blank items are dropped, to-dos move first, bad quantities are dropped and long text is cut.
        assertThat(list.items).containsExactly(
            TransferListItem("To-do last", type = "todo"),
            TransferListItem("Packed first"),
            TransferListItem("a".repeat(ContentLimits.MAX_ITEM_LENGTH)),
        ).inOrder()
    }

    @Test
    fun `S6 an import that fails part-way changes nothing`() = runTest {
        createEverything()
        val before = transfer.export()
        // Fails after Replace has deleted everything and inserted the first template.
        val failingTemplates = object : TemplateDao by database.templateDao() {
            override suspend fun insertItems(items: List<TemplateItemEntity>): List<Long> = error("Disk full")
        }
        val failing = OfflineDataTransferRepository(
            database.packingListDao(),
            failingTemplates,
            transaction,
            Clock.fixed(now, ZoneOffset.UTC),
            appInfo,
        )

        val result = runCatching { failing.import(before, ImportMode.Replace) }

        assertThat(result.exceptionOrNull()).hasMessageThat().isEqualTo("Disk full")
        assertThat(transfer.export()).isEqualTo(before)
    }
}
