package com.revolutiontech.pelipack.core.data.transfer

import com.google.common.truth.Truth.assertThat
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertThrows
import org.junit.Test

class TransferCodecTest {
    private val codec = TransferCodec()

    private fun decode(text: String) = codec.decode(text.byteInputStream())

    private fun errorOf(text: String) = assertThrows(TransferException::class.java) { decode(text) }.error

    private val golden = TransferFile(
        exportedAt = "2026-12-14T18:03:00Z",
        appVersion = "0.6.0",
        templates = listOf(
            TransferTemplate(
                "Essentials",
                listOf(
                    TransferTemplateItem("Charge devices", type = "todo"),
                    TransferTemplateItem("Phone"),
                    TransferTemplateItem("Change of clothes", quantity = TransferQuantityRule(perDay = true, max = 7)),
                    TransferTemplateItem("Toothbrush", quantity = TransferQuantityRule(count = 1)),
                ),
            ),
        ),
        lists = listOf(
            TransferList(
                name = "Lisbon",
                createdAt = "2026-12-01T09:00:00Z",
                updatedAt = "2026-12-10T21:15:00Z",
                tripDates = TransferTripDates("2027-06-11", "2027-06-13"),
                items = listOf(
                    TransferListItem("Charge devices", type = "todo"),
                    TransferListItem("Socks", quantity = 2, checked = true),
                    TransferListItem("Hat"),
                ),
            ),
            TransferList(
                name = "Ski week",
                createdAt = "2026-01-02T08:00:00Z",
                updatedAt = "2026-01-09T08:00:00Z",
                archivedAt = "2026-02-01T12:00:00Z",
                checkedSectionExpanded = false,
                items = listOf(TransferListItem("Gloves", checked = true)),
            ),
        ),
    )

    @Test
    fun `S7 the version 1 golden file keeps decoding to the same data`() {
        val stream = checkNotNull(javaClass.classLoader).getResourceAsStream("transfer-v1.json")
        assertThat(codec.decode(stream)).isEqualTo(golden)
        assertThat(golden.summary).isEqualTo(TransferSummary(activeLists = 1, archivedLists = 1, templates = 1))
    }

    @Test
    fun `encode writes the format and version and leaves defaults out, and decodes back`() {
        val output = ByteArrayOutputStream()
        codec.encode(golden, output)
        val text = output.toString()

        assertThat(text).contains("\"format\": \"pelipack\"")
        assertThat(text).contains("\"formatVersion\": 1")
        assertThat(text).doesNotContain("\"checked\": false")
        assertThat(text).doesNotContain("\"type\": \"pack\"")
        assertThat(text).doesNotContain("null")
        assertThat(decode(text)).isEqualTo(golden)
    }

    @Test
    fun `S6 unknown fields are ignored`() {
        val file =
            decode(
                """{"format":"pelipack","formatVersion":1,"colour":"red",""" +
                    """"lists":[{"name":"A","items":[],"pinned":true}]}""",
            )
        assertThat(file.lists.single().name).isEqualTo("A")
    }

    @Test
    fun `S6 a file that isn't JSON or isn't a Pelipack export is refused as not Pelipack`() {
        assertThat(errorOf("\u0089PNG binary")).isEqualTo(TransferError.NotPelipack)
        assertThat(errorOf("[1, 2, 3]")).isEqualTo(TransferError.NotPelipack)
        assertThat(errorOf("""{"name":"something else"}""")).isEqualTo(TransferError.NotPelipack)
        assertThat(errorOf("""{"format":"keep","formatVersion":1}""")).isEqualTo(TransferError.NotPelipack)
    }

    @Test
    fun `S6 a cut-off or malformed export is refused as damaged`() {
        assertThat(
            errorOf("""{"format":"pelipack","formatVersion":1,"lists":[{"name":"""),
        ).isEqualTo(TransferError.Damaged)
        assertThat(errorOf("""{"format":"pelipack"}""")).isEqualTo(TransferError.Damaged)
        assertThat(errorOf("""{"format":"pelipack","formatVersion":0}""")).isEqualTo(TransferError.Damaged)
        // A list without items, and an item text that isn't text.
        assertThat(
            errorOf("""{"format":"pelipack","formatVersion":1,"lists":[{"name":"A"}]}"""),
        ).isEqualTo(TransferError.Damaged)
        assertThat(
            errorOf("""{"format":"pelipack","formatVersion":1,"templates":[{"name":"A","items":[{"text":[1]}]}]}"""),
        ).isEqualTo(TransferError.Damaged)
    }

    @Test
    fun `S6 a newer format version is refused`() {
        assertThat(
            errorOf("""{"format":"pelipack","formatVersion":2,"lists":"anything"}"""),
        ).isEqualTo(TransferError.NewerVersion)
    }

    @Test
    fun `S6 a file over the size limit is refused before parsing`() {
        val huge = ByteArray(TransferCodec.MAX_BYTES + 1) { ' '.code.toByte() }
        val error = assertThrows(TransferException::class.java) { codec.decode(huge.inputStream()) }.error
        assertThat(error).isEqualTo(TransferError.Damaged)
    }
}
