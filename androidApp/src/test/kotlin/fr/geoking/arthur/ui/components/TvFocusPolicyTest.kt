package fr.geoking.arthur.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * TV focus vs selection policy: exactly one outline ring (the focused element).
 * Unfocused selection must use fill / check — never a teal outline.
 */
class TvFocusPolicyTest {
    @Test
    fun television_neverDrawsSelectionOutline() {
        assertFalse(TvFocusStyle.drawsSelectionOutline(isTelevision = true))
    }

    @Test
    fun phone_mayDrawSelectionOutline() {
        assertTrue(TvFocusStyle.drawsSelectionOutline(isTelevision = false))
    }
}
