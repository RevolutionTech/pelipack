package com.packinglist.core.data.repository

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.packinglist.core.database.PackingListDatabase
import com.packinglist.core.database.TransactionRunner
import com.packinglist.core.model.ListItem
import java.time.Clock
import java.time.Instant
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
    private lateinit var database: PackingListDatabase
    private lateinit var repository: OfflinePackingListRepository
    private lateinit var templates: OfflineTemplateRepository

    @Before
    fun setUp() {
        database =
            Room
                .inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext<Context>(),
                    PackingListDatabase::class.java,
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
        assertThat(summary.previewItems).containsExactly("B", "C", "D").inOrder()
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
}
