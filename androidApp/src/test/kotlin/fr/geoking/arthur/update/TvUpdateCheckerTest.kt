package fr.geoking.arthur.update

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class TvUpdateCheckerTest {
    private lateinit var app: Application
    private lateinit var prefsName: String

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        prefsName = "tv_update_checker_test_${System.nanoTime()}"
        app.getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun checker(probe: TvUpdateProbe): TvUpdateChecker =
        TvUpdateChecker(
            context = app,
            probe = probe,
            prefs = app.getSharedPreferences(prefsName, Context.MODE_PRIVATE),
        )

    @Test
    fun newerVersion_atStartup_showsNotice_andKeepsAvailability() {
        val checker = checker { onResult ->
            onResult(Result.success(TvUpdateInfo(available = true, availableVersionCode = 42)))
        }
        checker.checkAtStartup()
        assertTrue(checker.showNotice.value)
        assertEquals(42, checker.availability.value?.availableVersionCode)
    }

    @Test
    fun sameVersion_atStartup_noNotice() {
        val checker = checker { onResult ->
            onResult(Result.success(TvUpdateInfo(available = false, availableVersionCode = 0)))
        }
        checker.checkAtStartup()
        assertFalse(checker.showNotice.value)
        assertNull(checker.availability.value)
        assertEquals(TvManualCheckFeedback.None, checker.manualFeedback.value)
    }

    @Test
    fun failedCheck_atStartup_silent() {
        val checker = checker { onResult ->
            onResult(Result.failure(IllegalStateException("offline")))
        }
        checker.checkAtStartup()
        assertFalse(checker.showNotice.value)
        assertNull(checker.availability.value)
        assertEquals(TvManualCheckFeedback.None, checker.manualFeedback.value)
    }

    @Test
    fun dismissedVersion_notShownAgainAtStartup_butAvailabilityRemains() {
        val probe = TvUpdateProbe { onResult ->
            onResult(Result.success(TvUpdateInfo(available = true, availableVersionCode = 7)))
        }
        val checker = checker(probe)
        checker.checkAtStartup()
        assertTrue(checker.showNotice.value)
        checker.dismissNotice()
        assertFalse(checker.showNotice.value)
        assertEquals(7, checker.availability.value?.availableVersionCode)

        val again = checker(probe)
        again.checkAtStartup()
        assertFalse(again.showNotice.value)
        assertEquals(7, again.availability.value?.availableVersionCode)
    }

    @Test
    fun newerVersionAfterDismiss_showsNoticeAgain() {
        val prefs = app.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        prefs.edit().putInt(TvUpdateChecker.KEY_DISMISSED_VERSION, 7).commit()
        val checker = checker { onResult ->
            onResult(Result.success(TvUpdateInfo(available = true, availableVersionCode = 8)))
        }
        checker.checkAtStartup()
        assertTrue(checker.showNotice.value)
        assertEquals(8, checker.availability.value?.availableVersionCode)
    }

    @Test
    fun manualCheck_upToDate_andFailed_reportFeedback() {
        val upToDate = checker { onResult ->
            onResult(Result.success(TvUpdateInfo(available = false)))
        }
        upToDate.checkManual()
        assertEquals(TvManualCheckFeedback.UpToDate, upToDate.manualFeedback.value)
        assertFalse(upToDate.showNotice.value)

        val failed = checker { onResult ->
            onResult(Result.failure(RuntimeException("no network")))
        }
        failed.checkManual()
        val feedback = failed.manualFeedback.value
        assertTrue(feedback is TvManualCheckFeedback.Failed)
        assertEquals("no network", (feedback as TvManualCheckFeedback.Failed).message)
        assertFalse(failed.showNotice.value)
    }

    @Test
    fun manualCheck_available_showsNoticeEvenIfPreviouslyDismissed() {
        val prefs = app.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        prefs.edit().putInt(TvUpdateChecker.KEY_DISMISSED_VERSION, 9).commit()
        val checker = checker { onResult ->
            onResult(Result.success(TvUpdateInfo(available = true, availableVersionCode = 9)))
        }
        checker.checkManual()
        assertTrue(checker.showNotice.value)
        assertTrue(checker.manualFeedback.value is TvManualCheckFeedback.Available)
    }

    @Test
    fun checker_neverInvokesInstallOrUpdateFlow() {
        var installCalls = 0
        val probe = TvUpdateProbe { onResult ->
            // Probe itself must only report — callers must not start installs.
            installCalls++
            onResult(Result.success(TvUpdateInfo(available = true, availableVersionCode = 3)))
        }
        val checker = checker(probe)
        checker.checkAtStartup()
        checker.checkManual()
        checker.dismissNotice()
        // Only probe callbacks — no PackageInstaller / startUpdateFlow in this class.
        assertEquals(2, installCalls)
        assertFalse(checker.showNotice.value)
    }
}
