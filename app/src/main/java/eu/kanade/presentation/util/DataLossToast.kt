package eu.kanade.presentation.util

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Displays non-stacking warnings/confirmations for destructive or data-loss actions
 * capped at a maximum of 5 seconds.
 */
object DataLossToast {
    const val MAX_DURATION_MS: Long = 5_000L

    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }
    private var activeToast: Toast? = null

    fun show(context: Context, message: String) {
        val appContext = context.applicationContext
        val showAction = Runnable {
            activeToast?.cancel()
            activeToast = Toast.makeText(appContext, message, Toast.LENGTH_LONG).also {
                it.show()
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            showAction.run()
        } else {
            mainHandler.post(showAction)
        }
    }

    fun clampDurationMs(requestedMs: Long): Long = requestedMs.coerceIn(1_000L, MAX_DURATION_MS)

    suspend fun SnackbarHostState.showDataLossSnackbar(
        message: String,
        actionLabel: String? = null,
        maxDurationMs: Long = MAX_DURATION_MS,
    ): SnackbarResult {
        val boundedMs = clampDurationMs(maxDurationMs)
        currentSnackbarData?.dismiss()
        return withTimeoutOrNull(boundedMs) {
            showSnackbar(
                message = message,
                actionLabel = actionLabel,
                duration = SnackbarDuration.Indefinite,
            )
        } ?: run {
            currentSnackbarData?.dismiss()
            SnackbarResult.Dismissed
        }
    }
}
