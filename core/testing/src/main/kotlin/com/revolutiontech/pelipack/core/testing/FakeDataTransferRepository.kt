package com.revolutiontech.pelipack.core.testing

import com.revolutiontech.pelipack.core.data.transfer.DataTransferRepository
import com.revolutiontech.pelipack.core.data.transfer.ImportMode
import com.revolutiontech.pelipack.core.data.transfer.ImportResult
import com.revolutiontech.pelipack.core.data.transfer.TransferFile

/** Exports [exportFile] and records imports and undos, so ViewModel tests can check what was asked. */
class FakeDataTransferRepository(var exportFile: TransferFile = TransferFile()) : DataTransferRepository {
    val imports = mutableListOf<Pair<TransferFile, ImportMode>>()
    val undone = mutableListOf<ImportResult>()

    /** When set, the next import throws this. */
    var importFailure: Exception? = null

    override suspend fun export(): TransferFile = exportFile

    override suspend fun import(file: TransferFile, mode: ImportMode): ImportResult {
        importFailure?.let {
            importFailure = null
            throw it
        }
        imports += file to mode
        val offset = imports.size * 1000L
        return ImportResult(
            listIds = List(file.lists.size) { offset + it },
            templateIds = List(file.templates.size) { offset + 500 + it },
        )
    }

    override suspend fun undoImport(result: ImportResult) {
        undone += result
    }
}
