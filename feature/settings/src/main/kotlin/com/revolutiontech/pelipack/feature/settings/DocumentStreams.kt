package com.revolutiontech.pelipack.feature.settings

import android.content.Context
import androidx.core.net.toUri
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.FileNotFoundException
import java.io.InputStream
import java.io.OutputStream
import javax.inject.Inject

/**
 * Opens the files the user picked in the system file picker (product spec S-2, S-3), by their
 * content URI, and closes them after [read] or [write]. Blocking: call it off the main thread. An
 * interface so ViewModel tests don't need a content provider.
 */
interface DocumentStreams {
    /** @throws java.io.IOException or SecurityException when the file can't be opened. */
    fun <T> read(uri: String, block: (InputStream) -> T): T

    /** Truncates the file if it exists. @throws java.io.IOException or SecurityException. */
    fun write(uri: String, block: (OutputStream) -> Unit)
}

internal class ContentResolverDocumentStreams @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : DocumentStreams {
    override fun <T> read(uri: String, block: (InputStream) -> T): T {
        val input = context.contentResolver.openInputStream(uri.toUri()) ?: throw FileNotFoundException(uri)
        return input.use(block)
    }

    override fun write(uri: String, block: (OutputStream) -> Unit) {
        // "wt": write and truncate, so saving over a longer file leaves no old JSON at the end.
        val output = context.contentResolver.openOutputStream(uri.toUri(), "wt") ?: throw FileNotFoundException(uri)
        output.use(block)
    }
}

@Module
@InstallIn(SingletonComponent::class)
internal interface DocumentStreamsModule {
    @Binds
    fun bindDocumentStreams(streams: ContentResolverDocumentStreams): DocumentStreams
}
