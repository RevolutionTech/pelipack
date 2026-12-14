package com.revolutiontech.pelipack.core.data.transfer

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import javax.inject.Inject
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

/** Why a file can't be imported (product spec S-6). */
enum class TransferError { NotPelipack, Damaged, NewerVersion }

class TransferException(val error: TransferError, cause: Throwable? = null) : Exception(error.name, cause)

/**
 * Reads and writes [TransferFile]s. Blocking: call it off the main thread. It never closes the
 * streams it is given.
 */
class TransferCodec @Inject constructor() {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = false
        prettyPrint = true
    }

    fun encode(file: TransferFile, output: OutputStream) {
        output.write(json.encodeToString(TransferFile.serializer(), file).toByteArray())
        output.flush()
    }

    /** @throws TransferException when the file can't be imported. */
    fun decode(input: InputStream): TransferFile {
        val bytes = input.readAtMost(MAX_BYTES)
        val text = bytes.decodeToString()
        val element =
            try {
                json.parseToJsonElement(text)
            } catch (e: SerializationException) {
                // Text that starts like JSON is probably a cut-off export; anything else is another file.
                val error = if (text.trimStart().startsWith("{")) TransferError.Damaged else TransferError.NotPelipack
                fail(error, e)
            }
        val root = element as? JsonObject ?: fail(TransferError.NotPelipack)
        val format = (root["format"] as? JsonPrimitive)?.takeIf { it.isString }?.content
        if (format != TransferFile.FORMAT) fail(TransferError.NotPelipack)
        val version = (root["formatVersion"] as? JsonPrimitive)?.intOrNull
            ?: fail(TransferError.Damaged)
        when {
            version > TransferFile.FORMAT_VERSION -> fail(TransferError.NewerVersion)
            version < 1 -> fail(TransferError.Damaged)
        }
        return try {
            json.decodeFromJsonElement(TransferFile.serializer(), root)
        } catch (e: SerializationException) {
            fail(TransferError.Damaged, e)
        } catch (e: IllegalArgumentException) {
            fail(TransferError.Damaged, e)
        }
    }

    /** A file bigger than [limit] can't be an export the app could hold (100 lists of 500 items is ~4 MB). */
    private fun InputStream.readAtMost(limit: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(BUFFER_SIZE)
        while (true) {
            val count = read(buffer)
            if (count < 0) break
            output.write(buffer, 0, count)
            if (output.size() > limit) fail(TransferError.Damaged)
        }
        return output.toByteArray()
    }

    private fun fail(error: TransferError, cause: Throwable? = null): Nothing = throw TransferException(error, cause)

    companion object {
        const val MAX_BYTES = 10 * 1024 * 1024
        private const val BUFFER_SIZE = 64 * 1024
    }
}
