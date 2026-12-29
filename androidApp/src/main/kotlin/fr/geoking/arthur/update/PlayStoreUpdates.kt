package fr.geoking.arthur.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Opens the app's Play Store listing. Does **not** download or install an update.
 *
 * Play In-App Updates (AppUpdateManager flows) are unsupported on Android TV.
 * Callers must treat a `false` return as "store unavailable" and must not crash.
 */
object PlayStoreUpdates {
    fun openAppListing(context: Context): Boolean {
        val packageName = context.packageName
        val market = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://details?id=$packageName"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val web = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/apps/details?id=$packageName"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(market)
            true
        } catch (_: ActivityNotFoundException) {
            runCatching {
                context.startActivity(web)
                true
            }.getOrDefault(false)
        } catch (_: SecurityException) {
            // Some TV builds refuse market/web intents without a handler.
            false
        } catch (_: RuntimeException) {
            false
        }
    }
}
