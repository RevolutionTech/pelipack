package com.revolutiontech.pelipack.core.ui

import androidx.annotation.VisibleForTesting
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalResources
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** One snackbar to show. [onAction] runs in an app-lifetime UI scope, so it outlives the screen. */
data class SnackbarRequest(
    val message: UiText,
    val actionLabel: UiText? = null,
    val onAction: (suspend () -> Unit)? = null,
)

/**
 * App-wide snackbars. Any screen or ViewModel can show one; the app's root composable displays it
 * through [LocalSnackbarHostState], so a snackbar can survive navigating away from the screen that
 * showed it (product spec E-43).
 */
@Singleton
class SnackbarController @Inject constructor() {
    private val events = Channel<Event>(Channel.BUFFERED)

    internal val eventFlow: Flow<Event> = events.receiveAsFlow()

    /** For tests, where no app root collects the snackbars: what was asked to be shown. */
    @VisibleForTesting
    val shownRequests: Flow<SnackbarRequest>
        get() = eventFlow.filterIsInstance<Event.Show>().map { it.request }

    fun show(request: SnackbarRequest) {
        events.trySend(Event.Show(request))
    }

    /** Dismisses the snackbar on screen, if any. */
    fun dismiss() {
        events.trySend(Event.Dismiss)
    }

    internal sealed interface Event {
        data class Show(val request: SnackbarRequest) : Event

        data object Dismiss : Event
    }
}

/** The snackbar host every screen's Scaffold uses. Provided by the app's root composable. */
val LocalSnackbarHostState = staticCompositionLocalOf { SnackbarHostState() }

/** Shows [controller]'s snackbars on [hostState]. Call once, at the root of the app. */
@Composable
fun SnackbarControllerEffect(controller: SnackbarController, hostState: SnackbarHostState) {
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(controller, hostState) {
        var current: Job? = null
        controller.eventFlow.collect { event ->
            current?.cancel()
            hostState.currentSnackbarData?.dismiss()
            if (event is SnackbarController.Event.Show) {
                val request = event.request
                current = scope.launch {
                    val result = hostState.showSnackbar(
                        message = request.message.resolve(resources),
                        actionLabel = request.actionLabel?.resolve(resources),
                        duration = if (request.actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        request.onAction?.let { action -> scope.launch { action() } }
                    }
                }
            }
        }
    }
}
