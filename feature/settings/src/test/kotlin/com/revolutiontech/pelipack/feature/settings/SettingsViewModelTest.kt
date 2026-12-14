package com.revolutiontech.pelipack.feature.settings

import com.google.common.truth.Truth.assertThat
import com.revolutiontech.pelipack.core.data.AppInfo
import com.revolutiontech.pelipack.core.data.transfer.ImportMode
import com.revolutiontech.pelipack.core.data.transfer.TransferCodec
import com.revolutiontech.pelipack.core.data.transfer.TransferFile
import com.revolutiontech.pelipack.core.data.transfer.TransferList
import com.revolutiontech.pelipack.core.data.transfer.TransferListItem
import com.revolutiontech.pelipack.core.data.transfer.TransferSummary
import com.revolutiontech.pelipack.core.data.transfer.TransferTemplate
import com.revolutiontech.pelipack.core.testing.FakeDataTransferRepository
import com.revolutiontech.pelipack.core.testing.MainDispatcherRule
import com.revolutiontech.pelipack.core.ui.SnackbarController
import com.revolutiontech.pelipack.core.ui.SnackbarRequest
import com.revolutiontech.pelipack.core.ui.UiText
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    /** Files by URI, as the system picker would hand them over. */
    private class FakeStreams : DocumentStreams {
        val files = mutableMapOf<String, ByteArray>()
        var failWith: Exception? = null

        override fun <T> read(uri: String, block: (InputStream) -> T): T {
            failWith?.let { throw it }
            val bytes = files[uri] ?: throw IOException("No file $uri")
            return bytes.inputStream().use(block)
        }

        override fun write(uri: String, block: (OutputStream) -> Unit) {
            failWith?.let { throw it }
            val output = ByteArrayOutputStream()
            block(output)
            files[uri] = output.toByteArray()
        }
    }

    private val codec = TransferCodec()
    private val streams = FakeStreams()
    private val snackbar = SnackbarController()
    private val sample = TransferFile(
        templates = listOf(TransferTemplate("Essentials", emptyList())),
        lists = listOf(
            TransferList("Lisbon", listOf(TransferListItem("Socks"))),
            TransferList("Ski", emptyList(), archivedAt = "2026-02-01T12:00:00Z"),
        ),
    )
    private val repository = FakeDataTransferRepository(sample)
    private val shown = mutableListOf<SnackbarRequest>()

    private fun TestScope.settingsViewModel(): SettingsViewModel {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { snackbar.shownRequests.toList(shown) }
        return SettingsViewModel(
            repository = repository,
            files = TransferFiles(codec, streams, mainDispatcherRule.testDispatcher),
            snackbar = snackbar,
            appInfo = object : AppInfo {
                override val versionName = "0.6.0"
            },
            clock = Clock.fixed(Instant.parse("2026-12-14T10:00:00Z"), ZoneOffset.UTC),
        )
    }

    private fun fileWith(uri: String, text: String) {
        streams.files[uri] = text.toByteArray()
    }

    private fun SettingsViewModel.dialog() = uiState.value.dialog

    private val listsAndTemplates = UiText.Res(
        R.string.settings_imported,
        listOf(UiText.Plural(R.plurals.settings_list_count, 2), UiText.Plural(R.plurals.settings_template_count, 1)),
    )

    @Test
    fun `S1 S2 shows the version and suggests a dated file name`() = runTest {
        val state = settingsViewModel().uiState.value

        assertThat(state.versionName).isEqualTo("0.6.0")
        assertThat(state.exportFileName).isEqualTo("pelipack-2026-12-14.json")
        assertThat(state.isWorking).isFalse()
    }

    @Test
    fun `S2 export writes a file that decodes to the data and says what it saved`() = runTest {
        val viewModel = settingsViewModel()

        viewModel.onExportTo("content://out")

        assertThat(codec.decode(streams.files.getValue("content://out").inputStream())).isEqualTo(sample)
        assertThat(shown.single().message).isEqualTo(listsAndTemplates.copy(id = R.string.settings_exported))
        assertThat(viewModel.uiState.value.isWorking).isFalse()
    }

    @Test
    fun `S2 S3 cancelling a picker does nothing`() = runTest {
        val viewModel = settingsViewModel()

        viewModel.onExportTo(null)
        viewModel.onImportFrom(null)

        assertThat(streams.files).isEmpty()
        assertThat(viewModel.dialog()).isNull()
        assertThat(shown).isEmpty()
    }

    @Test
    fun `S2 a file that can't be saved shows an error`() = runTest {
        val viewModel = settingsViewModel()
        streams.failWith = SecurityException("Revoked")

        viewModel.onExportTo("content://out")

        assertThat(viewModel.dialog()).isEqualTo(SettingsDialog.Error(SettingsError.WriteFailed))
        assertThat(shown).isEmpty()
    }

    @Test
    fun `S3 S4 importing with Add shows the contents, adds and offers Undo`() = runTest {
        fileWith(
            "content://in",
            """{"format":"pelipack","formatVersion":1,"lists":[{"name":"A","items":[]},""" +
                """{"name":"B","items":[]}],"templates":[{"name":"T","items":[]}]}""",
        )
        val viewModel = settingsViewModel()

        viewModel.onImportFrom("content://in")
        assertThat(viewModel.dialog())
            .isEqualTo(SettingsDialog.ChooseImport(TransferSummary(activeLists = 2, archivedLists = 0, templates = 1)))
        viewModel.onImportAdd()

        assertThat(viewModel.dialog()).isNull()
        assertThat(repository.imports.single().second).isEqualTo(ImportMode.Add)
        assertThat(repository.imports.single().first.lists.map { it.name }).containsExactly("A", "B")
        val request = shown.single()
        assertThat(request.message).isEqualTo(listsAndTemplates)
        assertThat(request.actionLabel).isEqualTo(UiText.Res(R.string.settings_undo))

        checkNotNull(request.onAction).invoke()

        assertThat(repository.undone.single().listIds).hasSize(2)
    }

    @Test
    fun `S5 Replace asks again and then replaces, without Undo`() = runTest {
        fileWith("content://in", """{"format":"pelipack","formatVersion":1,"lists":[{"name":"A","items":[]}]}""")
        val viewModel = settingsViewModel()

        viewModel.onImportFrom("content://in")
        viewModel.onImportReplace()
        assertThat(viewModel.dialog()).isInstanceOf(SettingsDialog.ConfirmReplace::class.java)
        assertThat(repository.imports).isEmpty()
        viewModel.onConfirmReplace()

        assertThat(repository.imports.single().second).isEqualTo(ImportMode.Replace)
        assertThat(shown.single().actionLabel).isNull()
    }

    @Test
    fun `S3 cancelling the import dialog changes nothing`() = runTest {
        fileWith("content://in", """{"format":"pelipack","formatVersion":1}""")
        val viewModel = settingsViewModel()

        viewModel.onImportFrom("content://in")
        viewModel.onDismissDialog()
        viewModel.onImportAdd()

        assertThat(viewModel.dialog()).isNull()
        assertThat(repository.imports).isEmpty()
    }

    @Test
    fun `S6 files that can't be imported say why`() = runTest {
        val viewModel = settingsViewModel()
        fileWith("content://photo", "\u0089PNG")
        fileWith("content://newer", """{"format":"pelipack","formatVersion":7}""")
        fileWith("content://cut", """{"format":"pelipack","formatVersion":1,"lists":[""")

        viewModel.onImportFrom("content://photo")
        assertThat(viewModel.dialog()).isEqualTo(SettingsDialog.Error(SettingsError.NotPelipack))
        viewModel.onDismissDialog()
        viewModel.onImportFrom("content://newer")
        assertThat(viewModel.dialog()).isEqualTo(SettingsDialog.Error(SettingsError.NewerVersion))
        viewModel.onDismissDialog()
        viewModel.onImportFrom("content://cut")
        assertThat(viewModel.dialog()).isEqualTo(SettingsDialog.Error(SettingsError.Damaged))
        viewModel.onDismissDialog()
        viewModel.onImportFrom("content://missing")
        assertThat(viewModel.dialog()).isEqualTo(SettingsDialog.Error(SettingsError.ReadFailed))

        assertThat(repository.imports).isEmpty()
    }

    @Test
    fun `S6 a failed import says nothing changed`() = runTest {
        fileWith("content://in", """{"format":"pelipack","formatVersion":1}""")
        repository.importFailure = IllegalStateException("Disk full")
        val viewModel = settingsViewModel()

        viewModel.onImportFrom("content://in")
        viewModel.onImportAdd()

        assertThat(viewModel.dialog()).isEqualTo(SettingsDialog.Error(SettingsError.ImportFailed))
        assertThat(shown).isEmpty()
        assertThat(viewModel.uiState.value.isWorking).isFalse()
    }
}
