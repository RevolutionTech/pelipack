package com.revolutiontech.pelipack.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.revolutiontech.pelipack.core.data.transfer.TransferSummary
import com.revolutiontech.pelipack.core.designsystem.component.ConfirmDialog
import com.revolutiontech.pelipack.core.ui.LocalSnackbarHostState

/**
 * Import files may come labelled as JSON, plain text or unknown, depending on the app that saved
 * them; the parser rejects anything that isn't an export (product spec S-6).
 */
private val importMimeTypes = arrayOf("application/json", "text/plain", "application/octet-stream")

@Composable
internal fun SettingsRoute(modifier: Modifier = Modifier, viewModel: SettingsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        viewModel.onExportTo(it?.toString())
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        viewModel.onImportFrom(it?.toString())
    }
    SettingsScreen(
        uiState = uiState,
        onExport = { exportLauncher.launch(uiState.exportFileName) },
        onImport = { importLauncher.launch(importMimeTypes) },
        onImportAdd = viewModel::onImportAdd,
        onImportReplace = viewModel::onImportReplace,
        onConfirmReplace = viewModel::onConfirmReplace,
        onDismissDialog = viewModel::onDismissDialog,
        modifier = modifier,
    )
}

/** The Settings tab (product spec S-1): data export and import, and the app version. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onImportAdd: () -> Unit,
    onImportReplace: () -> Unit,
    onConfirmReplace: () -> Unit,
    onDismissDialog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(R.string.settings_title)) }) },
        snackbarHost = { SnackbarHost(LocalSnackbarHostState.current) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            SectionHeading(stringResource(R.string.settings_section_data))
            SettingsRow(
                icon = Icons.Outlined.FileUpload,
                title = stringResource(R.string.settings_export),
                description = stringResource(R.string.settings_export_description),
                enabled = !uiState.isWorking,
                onClick = onExport,
            )
            SettingsRow(
                icon = Icons.Outlined.FileDownload,
                title = stringResource(R.string.settings_import),
                description = stringResource(R.string.settings_import_description),
                enabled = !uiState.isWorking,
                onClick = onImport,
            )
            if (uiState.isWorking) {
                val working = stringResource(R.string.settings_working)
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .semantics { contentDescription = working },
                )
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            SectionHeading(stringResource(R.string.settings_section_about))
            ListItem(
                leadingContent = { Icon(Icons.Outlined.Info, contentDescription = null) },
                headlineContent = { Text(stringResource(R.string.settings_app_name)) },
                supportingContent = { Text(stringResource(R.string.settings_version, uiState.versionName)) },
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
            )
        }
    }

    when (val dialog = uiState.dialog) {
        is SettingsDialog.ChooseImport -> ChooseImportDialog(
            dialog.summary,
            onImportAdd,
            onImportReplace,
            onDismissDialog,
        )

        is SettingsDialog.ConfirmReplace -> ConfirmDialog(
            title = stringResource(R.string.settings_replace_title),
            text = stringResource(
                R.string.settings_replace_text,
                pluralStringResource(R.plurals.settings_list_count, dialog.summary.lists, dialog.summary.lists),
                pluralStringResource(
                    R.plurals.settings_template_count,
                    dialog.summary.templates,
                    dialog.summary.templates,
                ),
            ),
            confirmLabel = stringResource(R.string.settings_replace_confirm),
            dismissLabel = stringResource(R.string.settings_cancel),
            onConfirm = onConfirmReplace,
            onDismiss = onDismissDialog,
        )

        is SettingsDialog.Error -> ErrorDialog(dialog.error, onDismissDialog)

        null -> Unit
    }
}

@Composable
private fun SectionHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)
            .semantics { heading() },
    )
}

@Composable
private fun SettingsRow(icon: ImageVector, title: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    ListItem(
        leadingContent = { Icon(icon, contentDescription = null) },
        headlineContent = { Text(title) },
        supportingContent = { Text(description) },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.clickable(enabled = enabled, onClick = onClick),
    )
}

@Composable
private fun ChooseImportDialog(
    summary: TransferSummary,
    onAdd: () -> Unit,
    onReplace: () -> Unit,
    onDismiss: () -> Unit,
) {
    val lists = pluralStringResource(R.plurals.settings_list_count, summary.activeLists, summary.activeLists)
    val templates = pluralStringResource(R.plurals.settings_template_count, summary.templates, summary.templates)
    val contents =
        if (summary.archivedLists > 0) {
            val archived =
                pluralStringResource(R.plurals.settings_archived_count, summary.archivedLists, summary.archivedLists)
            stringResource(R.string.settings_import_contents_archived, lists, archived, templates)
        } else {
            stringResource(R.string.settings_import_contents, lists, templates)
        }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_import_title)) },
        text = { Text(contents + "\n\n" + stringResource(R.string.settings_import_explanation)) },
        // Three choices: Add is the safe default, so it sits last, where the confirm button usually is.
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                TextButton(onClick = onAdd) { Text(stringResource(R.string.settings_import_add)) }
                TextButton(onClick = onReplace) { Text(stringResource(R.string.settings_import_replace)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_cancel)) }
            }
        },
    )
}

@Composable
private fun ErrorDialog(error: SettingsError, onDismiss: () -> Unit) {
    val title = if (error ==
        SettingsError.WriteFailed
    ) {
        R.string.settings_error_export_title
    } else {
        R.string.settings_error_import_title
    }
    val text = when (error) {
        SettingsError.NotPelipack -> R.string.settings_error_not_pelipack
        SettingsError.Damaged -> R.string.settings_error_damaged
        SettingsError.NewerVersion -> R.string.settings_error_newer_version
        SettingsError.ReadFailed -> R.string.settings_error_read_failed
        SettingsError.WriteFailed -> R.string.settings_error_write_failed
        SettingsError.ImportFailed -> R.string.settings_error_import_failed
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = { Text(stringResource(text)) },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_ok)) } },
    )
}
