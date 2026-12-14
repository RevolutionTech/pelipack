package com.revolutiontech.pelipack.feature.settings

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.revolutiontech.pelipack.core.data.AppInfo
import com.revolutiontech.pelipack.core.data.transfer.DataTransferRepository
import com.revolutiontech.pelipack.core.data.transfer.ImportMode
import com.revolutiontech.pelipack.core.data.transfer.TransferFile
import com.revolutiontech.pelipack.core.data.transfer.TransferSummary
import com.revolutiontech.pelipack.core.ui.SnackbarController
import com.revolutiontech.pelipack.core.ui.SnackbarRequest
import com.revolutiontech.pelipack.core.ui.UiText
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class SettingsUiState(
    val versionName: String,
    /** Suggested by the "save" picker (S-2). */
    val exportFileName: String,
    val isWorking: Boolean = false,
    val dialog: SettingsDialog? = null,
)

@Immutable
sealed interface SettingsDialog {
    /** Add or Replace (product spec S-3). */
    data class ChooseImport(val summary: TransferSummary) : SettingsDialog

    /** The second question before Replace (S-5). */
    data class ConfirmReplace(val summary: TransferSummary) : SettingsDialog

    data class Error(val error: SettingsError) : SettingsDialog
}

/** Why an export or import failed (S-6). Each has its own message. */
enum class SettingsError { NotPelipack, Damaged, NewerVersion, ReadFailed, WriteFailed, ImportFailed }

/** Export and import of all data as a JSON file (product spec §4.8). */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: DataTransferRepository,
    private val files: TransferFiles,
    private val snackbar: SnackbarController,
    appInfo: AppInfo,
    clock: Clock,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        SettingsUiState(
            versionName = appInfo.versionName,
            exportFileName = "pelipack-${LocalDate.now(clock)}.json",
        ),
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    /** The file picked for import, waiting for Add or Replace. Lost on process death, like the dialog. */
    private var pending: TransferFile? = null

    /** [uri] is null when the user cancelled the picker, which does nothing (S-2). */
    fun onExportTo(uri: String?) {
        if (uri == null) return
        work {
            val file = repository.export()
            try {
                files.write(uri, file)
            } catch (e: TransferFailure) {
                fail(e.error)
                return@work
            }
            snackbar.show(SnackbarRequest(message = transferMessage(R.string.settings_exported, file.summary)))
        }
    }

    /** [uri] is null when the user cancelled the picker (S-3). */
    fun onImportFrom(uri: String?) {
        if (uri == null) return
        work {
            val file =
                try {
                    files.read(uri)
                } catch (e: TransferFailure) {
                    fail(e.error)
                    return@work
                }
            pending = file
            _uiState.update { it.copy(dialog = SettingsDialog.ChooseImport(file.summary)) }
        }
    }

    fun onImportAdd() {
        val file = pending ?: return
        importPending(file, ImportMode.Add)
    }

    /** Replace asks a second time (S-5). */
    fun onImportReplace() {
        val file = pending ?: return
        _uiState.update { it.copy(dialog = SettingsDialog.ConfirmReplace(file.summary)) }
    }

    fun onConfirmReplace() {
        val file = pending ?: return
        importPending(file, ImportMode.Replace)
    }

    /** Cancel on any dialog: nothing changes. */
    fun onDismissDialog() {
        pending = null
        _uiState.update { it.copy(dialog = null) }
    }

    private fun importPending(file: TransferFile, mode: ImportMode) {
        pending = null
        _uiState.update { it.copy(dialog = null) }
        work {
            // The import runs in one transaction that rolls back, so whatever goes wrong (most likely a
            // full disk), nothing has changed: say so rather than crash.
            val result = runCatching { repository.import(file, mode) }.getOrElse { error ->
                if (error is CancellationException) throw error
                fail(SettingsError.ImportFailed)
                return@work
            }
            val message = transferMessage(R.string.settings_imported, file.summary)
            snackbar.show(
                if (mode == ImportMode.Add) {
                    SnackbarRequest(
                        message = message,
                        actionLabel = UiText.Res(R.string.settings_undo),
                        onAction = { repository.undoImport(result) },
                    )
                } else {
                    SnackbarRequest(message = message)
                },
            )
        }
    }

    /** Runs [block] with the progress indicator shown (S-8); one transfer at a time. */
    private fun work(block: suspend () -> Unit) {
        if (_uiState.value.isWorking) return
        _uiState.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            try {
                block()
            } finally {
                _uiState.update { it.copy(isWorking = false) }
            }
        }
    }

    private fun fail(error: SettingsError) {
        _uiState.update { it.copy(dialog = SettingsDialog.Error(error)) }
    }
}

/** "Exported 6 lists and 5 templates": lists count active and archived. */
private fun transferMessage(id: Int, summary: TransferSummary) = UiText.Res(
    id,
    listOf(
        UiText.Plural(R.plurals.settings_list_count, summary.lists),
        UiText.Plural(R.plurals.settings_template_count, summary.templates),
    ),
)
