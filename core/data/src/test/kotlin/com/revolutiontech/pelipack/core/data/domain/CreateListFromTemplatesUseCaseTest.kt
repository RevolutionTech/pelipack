package com.revolutiontech.pelipack.core.data.domain

import com.google.common.truth.Truth.assertThat
import com.revolutiontech.pelipack.core.model.ItemType
import com.revolutiontech.pelipack.core.model.NewTemplateItem
import com.revolutiontech.pelipack.core.model.QuantityRule
import com.revolutiontech.pelipack.core.model.TripDates
import com.revolutiontech.pelipack.core.testing.FakePackingListRepository
import com.revolutiontech.pelipack.core.testing.FakeTemplateRepository
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.Test

class CreateListFromTemplatesUseCaseTest {
    private val templates = FakeTemplateRepository()
    private val lists = FakePackingListRepository()
    private val createList = CreateListFromTemplatesUseCase(templates, lists)

    @Test
    fun `N6 items follow template order, not selection order`() = runTest {
        val a = templates.create("A", listOf("a1", "a2"))
        templates.create("B", listOf("b1"))
        val c = templates.create("C", listOf("c1", "c2"))

        val id = createList(linkedSetOf(c, a), name = "")

        assertThat(lists.items(id).map { it.text }).containsExactly("a1", "a2", "c1", "c2").inOrder()
    }

    @Test
    fun `N7 duplicates are merged and the first spelling wins`() = runTest {
        val essentials = templates.create("Essentials", listOf("Phone charger", "Toothbrush"))
        val toiletries = templates.create("Toiletries", listOf(" toothbrush ", "Toothpaste", "TOOTHPASTE"))

        val id = createList(setOf(toiletries, essentials), name = "")

        assertThat(lists.items(id).map { it.text })
            .containsExactly("Phone charger", "Toothbrush", "Toothpaste")
            .inOrder()
    }

    @Test
    fun `N3 blank name defaults to template names joined in template order`() = runTest {
        val essentials = templates.create("Essentials", listOf("x"))
        val beach = templates.create("Beach", listOf("y"))

        val id = createList(setOf(beach, essentials), name = "  ")

        assertThat(lists.current.getValue(id).name).isEqualTo("Essentials + Beach")
    }

    @Test
    fun `N2 no templates selected makes an empty list with the given name`() = runTest {
        val id = createList(emptySet(), name = "Weekend")

        assertThat(lists.current.getValue(id).name).isEqualTo("Weekend")
        assertThat(lists.items(id)).isEmpty()
    }

    @Test
    fun `N8 all items start unchecked`() = runTest {
        val t = templates.create("T", listOf("a", "b"))
        val id = createList(setOf(t), name = "")
        assertThat(lists.items(id).none { it.isChecked }).isTrue()
    }

    @Test
    fun `mergeKey ignores case and whitespace`() {
        assertThat(mergeKey("  Travel   Adapter ")).isEqualTo(mergeKey("travel adapter"))
        assertThat(mergeKey("Socks")).isNotEqualTo(mergeKey("Sock"))
    }

    @Test
    fun `Q7 per-day rules use the trip length, Fri to Sun is 2 days`() = runTest {
        val essentials = templates.createWithItems(
            "Essentials",
            listOf(NewTemplateItem("Socks", QuantityRule.PerDay(7)), NewTemplateItem("Charger", QuantityRule.Fixed(1))),
        )
        val dates = TripDates(LocalDate.of(2027, 6, 11), LocalDate.of(2027, 6, 13))

        val id = createList(setOf(essentials), name = "", tripDates = dates)

        assertThat(lists.items(id).map { it.text to it.quantity })
            .containsExactly("Socks" to 2, "Charger" to 1)
            .inOrder()
        assertThat(lists.current.getValue(id).tripDates).isEqualTo(dates)
    }

    @Test
    fun `Q7 without dates the trip is one day, and long trips stop at the maximum`() = runTest {
        val t = templates.createWithItems("T", listOf(NewTemplateItem("Socks", QuantityRule.PerDay(7))))

        val noDates = createList(setOf(t), name = "")
        val long = createList(setOf(t), "", TripDates(LocalDate.of(2027, 6, 1), LocalDate.of(2027, 6, 11)))

        assertThat(lists.items(noDates).single().quantity).isEqualTo(1)
        assertThat(lists.current.getValue(noDates).tripDates).isNull()
        assertThat(lists.items(long).single().quantity).isEqualTo(7)
    }

    @Test
    fun `Q8 merged duplicates keep the first text and position and the largest quantity`() = runTest {
        val essentials = templates.createWithItems(
            "Essentials",
            listOf(NewTemplateItem("Socks", QuantityRule.PerDay(7)), NewTemplateItem("Hat"), NewTemplateItem("Map")),
        )
        val beach = templates.createWithItems(
            "Beach",
            listOf(
                NewTemplateItem("Towel"),
                NewTemplateItem("socks", QuantityRule.Fixed(5)),
                NewTemplateItem("hat", QuantityRule.Fixed(2)),
            ),
        )
        val dates = TripDates(LocalDate.of(2027, 6, 11), LocalDate.of(2027, 6, 14))

        val id = createList(setOf(beach, essentials), name = "", tripDates = dates)

        assertThat(lists.items(id).map { it.text to it.quantity })
            .containsExactly("Socks" to 5, "Hat" to 2, "Map" to null, "Towel" to null)
            .inOrder()
    }

    @Test
    fun `Q8 a larger per-day result beats a smaller fixed quantity`() {
        val a = com.revolutiontech.pelipack.core.model.Template(
            1,
            "A",
            0,
            listOf(com.revolutiontech.pelipack.core.model.TemplateItem(1, "Socks", 0, QuantityRule.Fixed(2))),
        )
        val b = com.revolutiontech.pelipack.core.model.Template(
            2,
            "B",
            1,
            listOf(com.revolutiontech.pelipack.core.model.TemplateItem(2, "Socks", 0, QuantityRule.PerDay(7))),
        )

        assertThat(mergedItems(listOf(a, b), days = 5).single().quantity).isEqualTo(5)
        assertThat(mergedItems(listOf(a, b), days = 1).single().quantity).isEqualTo(2)
    }

    @Test
    fun `T6 later template edits do not change the list`() = runTest {
        val t = templates.createWithItems("T", listOf(NewTemplateItem("Socks", QuantityRule.PerDay(7))))
        val id = createList(setOf(t), "", TripDates(LocalDate.of(2027, 6, 11), LocalDate.of(2027, 6, 13)))

        templates.setItemQuantity(templates.current.single().items.single().id, QuantityRule.Fixed(5))

        assertThat(lists.items(id).single().quantity).isEqualTo(2)
    }

    @Test
    fun `TD9 to-dos come first, then template order, merged per type without quantities`() = runTest {
        val a = templates.createWithItems(
            "A",
            listOf(
                NewTemplateItem("Socks", QuantityRule.PerDay(5)),
                NewTemplateItem("Passport", null, ItemType.TODO),
                NewTemplateItem("Book taxi", null, ItemType.TODO),
            ),
        )
        val b = templates.createWithItems(
            "B",
            listOf(
                NewTemplateItem("book  TAXI", null, ItemType.TODO),
                NewTemplateItem("Passport", QuantityRule.Fixed(1)),
                NewTemplateItem("Pay deposit", null, ItemType.TODO),
            ),
        )

        val id =
            createList(
                setOf(b, a),
                name = "",
                tripDates = TripDates(LocalDate.of(2026, 12, 18), LocalDate.of(2026, 12, 20)),
            )

        assertThat(lists.items(id).map { Triple(it.text, it.type, it.quantity) })
            .containsExactly(
                Triple("Passport", ItemType.TODO, null),
                Triple("Book taxi", ItemType.TODO, null),
                Triple("Pay deposit", ItemType.TODO, null),
                Triple("Socks", ItemType.PACK, 2),
                Triple("Passport", ItemType.PACK, 1),
            ).inOrder()
    }
}
