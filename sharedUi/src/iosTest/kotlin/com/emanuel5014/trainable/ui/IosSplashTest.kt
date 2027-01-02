package com.emanuel5014.trainable.ui

import androidx.compose.ui.graphics.Color
import com.emanuel5014.trainable.ui.splash.SplashLook
import kotlin.test.*

class IosSplashTest {
    private fun assertNear(expected: Float, actual: Float) = assertEquals(expected, actual, 0.001f)

    @Test fun withNoLogoToLandOnTheOverlayGrowsAndFades() {
        val start = splashFadeOut(0)
        assertNear(1f, start.alpha); assertNear(1f, start.scale)
        val end = splashFadeOut(SPLASH_FADE_MILLIS)
        assertNear(0f, end.alpha); assertNear(1.08f, end.scale)
        assertTrue(splashFadeOut(SPLASH_FADE_MILLIS / 2).alpha > 0.5f, "accelerates: slow at first")
    }

    @Test fun theColoursAreKeptForTheNextLaunch() {
        val look = SplashLook(Color.Black, Color(0xFF3D63FF), Color(0xFF22D3EE), Color(0xFFF5F5F7), dark = true)
        assertEquals(look, decodeSplashLook(look.encoded()))
        assertNull(decodeSplashLook(null))
        assertNull(decodeSplashLook("1,2,x,4,0"))
        assertNull(decodeSplashLook("1,2"))
    }
}
