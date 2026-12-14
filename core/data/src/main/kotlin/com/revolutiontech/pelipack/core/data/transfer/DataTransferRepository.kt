package com.revolutiontech.pelipack.core.data.transfer

/** Product spec S-3 – S-5. */
enum class ImportMode { Add, Replace }

/** What an import created, so Add can be undone (S-4). */
data class ImportResult(val listIds: List<Long>, val templateIds: List<Long>)

/** Export and import of all lists and templates (product spec §4.8, technical spec §6.6). */
interface DataTransferRepository {
    /** Every list and template, read in one transaction so the snapshot is consistent. */
    suspend fun export(): TransferFile

    /** Fixes values the app can't use (S-6), then writes everything in one transaction. */
    suspend fun import(file: TransferFile, mode: ImportMode): ImportResult

    /** Undo for [ImportMode.Add]: deletes exactly what that import created. */
    suspend fun undoImport(result: ImportResult)
}
