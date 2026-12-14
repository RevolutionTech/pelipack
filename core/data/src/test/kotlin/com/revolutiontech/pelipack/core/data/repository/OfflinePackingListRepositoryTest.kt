package com.revolutiontech.pelipack.core.data.repository

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.revolutiontech.pelipack.core.database.PelipackDatabase
import com.revolutiontech.pelipack.core.database.TransactionRunner
import com.revolutiontech.pelipack.core.model.ItemType
import com.revolutiontech.pelipack.core.model.ListItem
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
class OfflinePackingListRepositoryTest {
    private lateinit var database: PelipackDatabase
    private lateinit var repository: OfflinePackingListRepository
    private lateinit var templates: OfflineTemplateRepository

    @Before
    fun setUp() {
        database =
            Room
                .inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext<Context>(),
                    PelipackDatabase::class.java,
                ).allowMainThreadQueries()
                .build()
        val transaction =
            object : TransactionRunner {
                override suspend fun <T> invoke(block: suspend () -> T): T = database.withTransaction { block() }
            }
        val clock = Clock.fixed(Instant.parse("2026-12-14T10:00:00Z"), ZoneOffset.UTC)
        repository = OfflinePackingListRepository(database.packingListDao(), transaction, clock)
        templates = OfflineTemplateRepository(database.templateDao(), transaction, clock)
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun `createList stores trimmed items in order and skips blanks`() = runTest {
        val id = repository.createList(" Trip ", listOf(" a ", "", "b"))

        val list = repository.getList(id)!!
        assertThat(list.name).isEqualTo("Trip")
        assertThat(list.items.map { it.text }).containsExactly("a", "b").inOrder()
        assertThat(list.items.map { it.position }).containsExactly(0, 1).inOrder()
    }

    @Test
    fun `checking keeps position so unchecking restores order`() = runTest {
        val id = repository.createList("Trip", listOf("A", "B", "C"))
        val (a, b, c) = repository.getList(id)!!.items.map { it.id }

        repository.setChecked(b, true)
        repository.moveItem(id, c, beforeItemId = a)
        repository.setChecked(b, false)

        assertThat(repository.getList(id)!!.items.map { it.text }).containsExactly("C", "A", "B").inOrder()
    }

    @Test
    fun `insertItems after an item renumbers densely`() = runTest {
        val id = repository.createList("Trip", listOf("A", "B"))
        val a =
            repository
                .getList(id)!!
                .items
                .first()
                .id

        repository.insertItems(id, afterItemId = a, texts = listOf("X", "Y"))

        val items = repository.getList(id)!!.items
        assertThat(items.map { it.text }).containsExactly("A", "X", "Y", "B").inOrder()
        assertThat(items.map { it.position }).containsExactly(0, 1, 2, 3).inOrder()
    }

    @Test
    fun `E11 insertItemsBefore the first item puts it at the top and renumbers`() = runTest {
        val id = repository.createList("Trip", listOf("A", "B"))
        val a = repository.getList(id)!!.items.first().id

        val newIds = repository.insertItemsBefore(id, beforeItemId = a, texts = listOf(""))

        val items = repository.getList(id)!!.items
        assertThat(items.map { it.text }).containsExactly("", "A", "B").inOrder()
        assertThat(items.first().id).isEqualTo(newIds.single())
        assertThat(items.map { it.position }).containsExactly(0, 1, 2).inOrder()
    }

    @Test
    fun `delete then restore brings items back with ids, state and positions`() = runTest {
        val id = repository.createList("Trip", listOf("A", "B", "C"))
        val b = repository.getList(id)!!.items[1]
        repository.setChecked(b.id, true)
        val snapshot = repository.getList(id)!!.items[1]

        repository.deleteItems(id, setOf(b.id))
        repository.restoreItems(id, listOf(snapshot))

        val items = repository.getList(id)!!.items
        assertThat(items.map { it.text }).containsExactly("A", "B", "C").inOrder()
        assertThat(items[1]).isEqualTo(ListItem(b.id, "B", isChecked = true, position = 1))
    }

    @Test
    fun `archive moves list between active and archived`() = runTest {
        val id = repository.createList("Trip", listOf("A"))

        repository.setArchived(setOf(id), archived = true)
        assertThat(repository.observeActiveSummaries().first()).isEmpty()
        assertThat(
            repository
                .observeArchivedSummaries()
                .first()
                .single()
                .id,
        ).isEqualTo(id)

        repository.setArchived(setOf(id), archived = false)
        assertThat(
            repository
                .observeActiveSummaries()
                .first()
                .single()
                .id,
        ).isEqualTo(id)
    }

    @Test
    fun `summary counts checked items and previews unchecked ones`() = runTest {
        val id = repository.createList("Trip", listOf("A", "B", "C", "D", "E"))
        repository.setChecked(
            repository
                .getList(id)!!
                .items
                .first()
                .id,
            true,
        )

        val summary = repository.observeActiveSummaries().first().single()
        assertThat(summary.checkedCount).isEqualTo(1)
        assertThat(summary.totalCount).isEqualTo(5)
        assertThat(summary.previewItems.map { it.text }).containsExactly("B", "C", "D").inOrder()
    }

    @Test
    fun `deleting a list cascades to its items`() = runTest {
        val id = repository.createList("Trip", listOf("A", "B"))
        repository.delete(setOf(id))
        assertThat(database.packingListDao().getItems(id)).isEmpty()
    }

    @Test
    fun `T6 lists are copies - editing the template does not change the list`() = runTest {
        val templateId = templates.create("Toiletries", listOf("Toothbrush"))
        val listId =
            repository.createList(
                "Trip",
                templates
                    .getTemplates()
                    .single()
                    .items
                    .map { it.text },
            )

        templates.updateItemText(
            templates
                .getTemplates()
                .single()
                .items
                .single()
                .id,
            "Floss",
        )

        assertThat(
            repository
                .getList(listId)!!
                .items
                .single()
                .text,
        ).isEqualTo("Toothbrush")
        assertThat(
            templates
                .getTemplates()
                .single { it.id == templateId }
                .items
                .single()
                .text,
        ).isEqualTo("Floss")
    }

    @Test
    fun `templates move and stay densely ordered after delete`() = runTest {
        val a = templates.create("A")
        val b = templates.create("B")
        val c = templates.create("C")

        templates.move(c, beforeTemplateId = a)
        assertThat(templates.getTemplates().map { it.id }).containsExactly(c, a, b).inOrder()

        templates.delete(a)
        assertThat(templates.getTemplates().map { it.position }).containsExactly(0, 1).inOrder()
    }

    @Test
    fun `Q2 quantities and trip dates are stored, changed and cleared`() = runTest {
        val dates = TripDates(LocalDate.of(2027, 6, 11), LocalDate.of(2027, 6, 13))
        val id = repository.createList("Trip", listOf(NewListItem("Socks", 2), NewListItem("Hat")), dates)

        val created = repository.getList(id)!!
        assertThat(created.tripDates).isEqualTo(dates)
        assertThat(created.items.map { it.quantity }).containsExactly(2, null).inOrder()

        val socks = created.items.first().id
        repository.setItemQuantity(socks, 4)
        repository.setItemQuantity(created.items.last().id, 1)
        assertThat(repository.getList(id)!!.items.map { it.quantity }).containsExactly(4, 1).inOrder()

        repository.setItemQuantity(socks, null)
        assertThat(repository.getList(id)!!.items.first().quantity).isNull()
    }

    @Test
    fun `Q9a changing dates keeps every item and quantity`() = runTest {
        val id = repository.createList(
            "Trip",
            listOf(NewListItem("Socks", 2)),
            TripDates(LocalDate.of(2027, 6, 11), LocalDate.of(2027, 6, 13)),
        )
        val before = repository.getList(id)!!.items

        val later = TripDates(LocalDate.of(2027, 6, 11), LocalDate.of(2027, 6, 18))
        repository.setTripDates(id, later)
        assertThat(repository.getList(id)!!.tripDates).isEqualTo(later)
        assertThat(repository.observeActiveSummaries().first().single().tripDates).isEqualTo(later)
        repository.setTripDates(id, null)

        val after = repository.getList(id)!!
        assertThat(after.tripDates).isNull()
        assertThat(after.items).isEqualTo(before)
    }

    @Test
    fun `Q10 duplicate and restore keep quantities and dates`() = runTest {
        val dates = TripDates(LocalDate.of(2027, 6, 11), LocalDate.of(2027, 6, 13))
        val id = repository.createList("Trip", listOf(NewListItem("Socks", 3), NewListItem("Hat")), dates)
        val socks = repository.getList(id)!!.items.first()

        val copy = repository.getList(repository.duplicate(id))!!
        assertThat(copy.tripDates).isEqualTo(dates)
        assertThat(copy.items.map { it.text to it.quantity }).containsExactly("Socks" to 3, "Hat" to null).inOrder()

        repository.deleteItems(id, setOf(socks.id))
        repository.restoreItems(id, listOf(socks))
        assertThat(repository.getList(id)!!.items.first()).isEqualTo(socks)
    }

    @Test
    fun `Q3 template quantity rules are stored, copied and restored`() = runTest {
        val id = templates.createWithItems(
            "Beach",
            listOf(
                NewTemplateItem("Socks", QuantityRule.PerDay(7)),
                NewTemplateItem("Towel", QuantityRule.Fixed(2)),
                NewTemplateItem("Hat"),
            ),
        )
        val items = templates.getTemplates().single().items
        assertThat(items.map { it.quantity })
            .containsExactly(QuantityRule.PerDay(7), QuantityRule.Fixed(2), null)
            .inOrder()

        templates.setItemQuantity(items[2].id, QuantityRule.PerDay(3))
        templates.setItemQuantity(items[0].id, null)
        assertThat(templates.getTemplates().single().items.map { it.quantity })
            .containsExactly(null, QuantityRule.Fixed(2), QuantityRule.PerDay(3))
            .inOrder()

        val copy = templates.duplicate(id)
        assertThat(templates.getTemplates().first { it.id == copy }.items.map { it.quantity })
            .containsExactly(null, QuantityRule.Fixed(2), QuantityRule.PerDay(3))
            .inOrder()

        val towel = templates.getTemplates().first { it.id == id }.items[1]
        templates.deleteItems(id, setOf(towel.id))
        templates.restoreItems(id, listOf(towel))
        assertThat(templates.getTemplates().first { it.id == id }.items[1]).isEqualTo(towel)
    }

    @Test
    fun `bad stored quantities read as no quantity`() = runTest {
        val id = repository.createList("Trip", listOf(NewListItem("Socks")), null)
        val itemId = repository.getList(id)!!.items.single().id
        database.packingListDao().setQuantity(itemId, 0)

        assertThat(repository.getList(id)!!.items.single().quantity).isNull()
    }

    @Test
    fun `to-dos come first, keep no quantity and count in the card progress`() = runTest {
        val id = repository.createList(
            "Trip",
            listOf(
                NewListItem("Socks", 3),
                NewListItem("Book hotel", 2, ItemType.TODO),
                NewListItem("Hat"),
                NewListItem("Pay deposit", type = ItemType.TODO),
            ),
            null,
        )
        val items = repository.getList(id)!!.items
        assertThat(items.map { Triple(it.text, it.type, it.quantity) })
            .containsExactly(
                Triple("Book hotel", ItemType.TODO, null),
                Triple("Pay deposit", ItemType.TODO, null),
                Triple("Socks", ItemType.PACK, 3),
                Triple("Hat", ItemType.PACK, null),
            ).inOrder()

        repository.setChecked(items[0].id, true)
        repository.setChecked(items[2].id, true)
        val summary = repository.observeActiveSummaries().first().single()
        assertThat(summary.checkedCount).isEqualTo(2)
        assertThat(summary.totalCount).isEqualTo(4)
        assertThat(summary.previewItems.map { it.text }).containsExactly("Pay deposit", "Hat").inOrder()
    }

    @Test
    fun `changing type moves the item across the boundary and clears its quantity`() = runTest {
        val id = repository.createList(
            "Trip",
            listOf(NewListItem("Book hotel", type = ItemType.TODO), NewListItem("Socks", 3), NewListItem("Hat")),
            null,
        )
        val (hotel, socks, hat) = repository.getList(id)!!.items

        repository.setItemType(hat.id, ItemType.TODO)
        assertThat(repository.getList(id)!!.items.map { it.text })
            .containsExactly("Book hotel", "Hat", "Socks").inOrder()

        repository.setItemType(socks.id, ItemType.TODO)
        repository.setItemType(hotel.id, ItemType.PACK)
        val after = repository.getList(id)!!.items
        assertThat(after.map { it.text }).containsExactly("Hat", "Socks", "Book hotel").inOrder()
        assertThat(after.single { it.text == "Socks" }.quantity).isNull()

        val newIds = repository.insertItems(
            id,
            afterItemId = after.last().id,
            texts = listOf("Call bank"),
            ItemType.TODO,
        )
        val final = repository.getList(id)!!.items
        assertThat(final.map { it.text }).containsExactly("Hat", "Socks", "Call bank", "Book hotel").inOrder()
        assertThat(final.single { it.id == newIds.single() }.type).isEqualTo(ItemType.TODO)

        repository.deleteItems(id, setOf(socks.id))
        repository.restoreItems(id, listOf(after.single { it.text == "Socks" }))
        assertThat(repository.getList(id)!!.items.map { it.text })
            .containsExactly("Hat", "Socks", "Call bank", "Book hotel").inOrder()
    }

    @Test
    fun `template to-dos come first and lose their quantity`() = runTest {
        val id = templates.createWithItems(
            "Abroad",
            listOf(NewTemplateItem("Adapter", QuantityRule.Fixed(1)), NewTemplateItem("Passport", null, ItemType.TODO)),
        )
        val items = templates.getTemplates().single().items
        assertThat(items.map { it.text }).containsExactly("Passport", "Adapter").inOrder()

        templates.setItemType(items[1].id, ItemType.TODO)
        val after = templates.getTemplates().single { it.id == id }.items
        assertThat(after.map { it.type }).containsExactly(ItemType.TODO, ItemType.TODO)
        assertThat(after.single { it.text == "Adapter" }.quantity).isNull()
        val copy = templates.duplicate(id)
        assertThat(templates.getTemplates().first { it.id == copy }.items.map { it.type })
            .containsExactly(ItemType.TODO, ItemType.TODO)
    }
}
