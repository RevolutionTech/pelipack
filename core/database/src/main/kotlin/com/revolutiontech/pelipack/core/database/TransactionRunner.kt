package com.revolutiontech.pelipack.core.database

import androidx.room.withTransaction
import javax.inject.Inject

/** Runs a block in one database transaction, so multi-row writes are atomic. */
interface TransactionRunner {
    suspend operator fun <T> invoke(block: suspend () -> T): T
}

internal class RoomTransactionRunner @Inject constructor(private val database: PelipackDatabase) :
    TransactionRunner {
    override suspend fun <T> invoke(block: suspend () -> T): T = database.withTransaction { block() }
}
