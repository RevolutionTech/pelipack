package com.revolutiontech.pelipack.feature.settings

import com.revolutiontech.pelipack.core.data.di.IoDispatcher
import com.revolutiontech.pelipack.core.data.transfer.TransferCodec
import com.revolutiontech.pelipack.core.data.transfer.TransferError
import com.revolutiontech.pelipack.core.data.transfer.TransferException
import com.revolutiontech.pelipack.core.data.transfer.TransferFile
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Why reading or writing a picked file failed; [error] says what to tell the user (S-6). */
class TransferFailure(val error: SettingsError, cause: Throwable) : Exception(error.name, cause)

/** Reads and writes export files at picked URIs, off the main thread. */
class TransferFiles @Inject constructor(
    private val codec: TransferCodec,
    private val streams: DocumentStreams,
    @param:IoDispatcher private val io: CoroutineDispatcher,
) {
    /** @throws TransferFailure with [SettingsError.WriteFailed]. */
    suspend fun write(uri: String, file: TransferFile) = withContext(io) {
        try {
            streams.write(uri) { codec.encode(file, it) }
        } catch (e: IOException) {
            throw TransferFailure(SettingsError.WriteFailed, e)
        } catch (e: SecurityException) {
            // The app lost its permission for the URI, for example after the provider app was removed.
            throw TransferFailure(SettingsError.WriteFailed, e)
        }
    }

    /** @throws TransferFailure saying why the file can't be imported. */
    suspend fun read(uri: String): TransferFile = withContext(io) {
        try {
            streams.read(uri) { codec.decode(it) }
        } catch (e: TransferException) {
            throw TransferFailure(e.error.toSettingsError(), e)
        } catch (e: IOException) {
            throw TransferFailure(SettingsError.ReadFailed, e)
        } catch (e: SecurityException) {
            throw TransferFailure(SettingsError.ReadFailed, e)
        }
    }
}

private fun TransferError.toSettingsError(): SettingsError = when (this) {
    TransferError.NotPelipack -> SettingsError.NotPelipack
    TransferError.Damaged -> SettingsError.Damaged
    TransferError.NewerVersion -> SettingsError.NewerVersion
}
