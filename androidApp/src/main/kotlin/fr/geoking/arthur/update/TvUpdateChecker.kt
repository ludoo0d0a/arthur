package fr.geoking.arthur.update

import android.content.Context
import android.content.SharedPreferences
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Result of probing Play for a newer APK — never starts an update or install. */
data class TvUpdateInfo(
    val available: Boolean,
    val availableVersionCode: Int = 0,
)

/**
 * Soft availability probe for Android TV.
 *
 * Play In-App Updates are unsupported on TV and Google forbids apps from
 * downloading/installing themselves there. This checker only reads
 * [AppUpdateManager] info (or a test [probe]) and never starts a Play Core
 * update flow, APK download, or package install.
 */
fun interface TvUpdateProbe {
    fun check(onResult: (Result<TvUpdateInfo>) -> Unit)
}

fun playCoreTvUpdateProbe(context: Context): TvUpdateProbe {
    val manager = AppUpdateManagerFactory.create(context.applicationContext)
    return TvUpdateProbe { onResult ->
        runCatching {
            manager.appUpdateInfo
                .addOnSuccessListener { info ->
                    val available =
                        info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
                    val code = runCatching { info.availableVersionCode() }.getOrDefault(0)
                    onResult(Result.success(TvUpdateInfo(available = available, availableVersionCode = code)))
                }
                .addOnFailureListener { error ->
                    onResult(Result.failure(error))
                }
        }.onFailure { error ->
            onResult(Result.failure(error))
        }
    }
}

sealed class TvManualCheckFeedback {
    data object None : TvManualCheckFeedback()
    data object UpToDate : TvManualCheckFeedback()
    data class Available(val versionCode: Int) : TvManualCheckFeedback()
    data class Failed(val message: String = "") : TvManualCheckFeedback()
}

class TvUpdateChecker(
    context: Context,
    private val probe: TvUpdateProbe = playCoreTvUpdateProbe(context),
    private val prefs: SharedPreferences = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE),
) {
    private val _availability = MutableStateFlow<TvUpdateInfo?>(null)
    /** Last successful probe that found an update (survives notice dismiss). */
    val availability: StateFlow<TvUpdateInfo?> = _availability.asStateFlow()

    private val _showNotice = MutableStateFlow(false)
    /** Non-blocking notice on the control plane — never shown over Ambient. */
    val showNotice: StateFlow<Boolean> = _showNotice.asStateFlow()

    private val _manualFeedback = MutableStateFlow<TvManualCheckFeedback>(TvManualCheckFeedback.None)
    val manualFeedback: StateFlow<TvManualCheckFeedback> = _manualFeedback.asStateFlow()

    /** Startup / automatic check: silent when up to date, failed, or already dismissed. */
    fun checkAtStartup() {
        probe.check { result ->
            result.fold(
                onSuccess = { info ->
                    if (!info.available) {
                        _availability.value = null
                        _showNotice.value = false
                        return@fold
                    }
                    _availability.value = info
                    val dismissed = prefs.getInt(KEY_DISMISSED_VERSION, 0)
                    val code = info.availableVersionCode
                    _showNotice.value = code <= 0 || code != dismissed
                },
                onFailure = {
                    // Offline / Play probe failure: nothing at startup.
                },
            )
        }
    }

    /** Settings → Check for updates: always surfaces a short result. */
    fun checkManual() {
        probe.check { result ->
            result.fold(
                onSuccess = { info ->
                    if (info.available) {
                        _availability.value = info
                        _showNotice.value = true
                        _manualFeedback.value =
                            TvManualCheckFeedback.Available(info.availableVersionCode)
                    } else {
                        _availability.value = null
                        _showNotice.value = false
                        _manualFeedback.value = TvManualCheckFeedback.UpToDate
                    }
                },
                onFailure = { error ->
                    _manualFeedback.value =
                        TvManualCheckFeedback.Failed(error.message.orEmpty())
                },
            )
        }
    }

    fun dismissNotice() {
        val code = _availability.value?.availableVersionCode ?: 0
        if (code > 0) {
            prefs.edit().putInt(KEY_DISMISSED_VERSION, code).apply()
        }
        _showNotice.value = false
        if (_manualFeedback.value is TvManualCheckFeedback.Available) {
            _manualFeedback.value = TvManualCheckFeedback.None
        }
    }

    fun clearManualFeedback() {
        _manualFeedback.value = TvManualCheckFeedback.None
    }

    companion object {
        const val PREFS = "tv_update_checker"
        const val KEY_DISMISSED_VERSION = "dismissed_version_code"
    }
}
