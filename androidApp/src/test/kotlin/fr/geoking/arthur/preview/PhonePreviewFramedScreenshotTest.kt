package fr.geoking.arthur.preview

import android.app.Application
import fr.geoking.arthur.phone.theme.ArthurTheme
import fr.geoking.arthur.shared.domain.ArtUniverse
import fr.geoking.arthur.shared.marketplace.FakePackOwnership
import fr.geoking.arthur.ui.components.PackFamily
import fr.geoking.arthur.ui.components.PackSelection
import fr.geoking.arthur.ui.screens.AmbientScreenContent
import fr.geoking.arthur.ui.screens.ControlPlaneContent
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Framed phone screenshots (device chassis) — Scora-aligned.
 *
 * Run: `./gradlew :androidApp:generatePhoneScreenshotsFramed -PscreenshotLocales=en,fr`
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    // Must match a jar staged by :syncRobolectricDeps (API 28 + 34 only).
    sdk = [34],
    application = Application::class,
    qualifiers = PhoneFramedQualifiers,
)
class PhonePreviewFramedScreenshotTest {
    /** Diamond unlocks every content pack so Genart covers render without lock badges. */
    private val ownedPacks = FakePackOwnership().also { it.unlockAll() }

    @Test
    fun control_plane_framed() {
        // Home Gallery only shows five family tiles → mostly empty. Open Genart under
        // the Generative universe so the real topic grid + cover art fills the phone.
        PhonePreviewScreenshotCapture.capture(
            fileName = "control_plane.png",
            withFrame = true,
        ) {
            ArthurTheme {
                ControlPlaneContent(
                    openedFamily = PackFamily.Genart,
                    selection = PackSelection(PackFamily.Genart),
                    onOpenFamily = {},
                    onSelectSubPack = {},
                    onBackToHome = {},
                    onStartAmbient = {},
                    packOwnership = ownedPacks,
                    activeUniverse = ArtUniverse.Generative,
                )
            }
        }
    }

    @Test
    fun ambient_framed() {
        PhonePreviewScreenshotCapture.capture(
            fileName = "ambient.png",
            withFrame = true,
        ) {
            // Built inside capture so titles follow the active Robolectric locale.
            val ambientArtwork = PhoneAmbientScreenshotArtwork.artwork()
            ArthurTheme {
                AmbientScreenContent(
                    title = ambientArtwork.title,
                    artwork = ambientArtwork,
                )
            }
        }
    }
}
