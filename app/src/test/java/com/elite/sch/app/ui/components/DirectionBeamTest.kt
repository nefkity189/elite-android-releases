package com.elite.sch.app.ui.components

import android.graphics.Color
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], shadows = [])
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
class DirectionBeamTest {
    @Test fun beamIsVisibleWhiteTranslucentAndPointsNorth() {
        val beam = createDirectionBeam()
        val pixel = beam.getPixel(64, 30)
        assertTrue(Color.alpha(pixel) in 60..230)
        assertTrue("Beam pixel: ${Integer.toHexString(pixel)}", Color.red(pixel) > 220)
        assertEquals(Color.red(pixel), Color.green(pixel))
        assertEquals(0, Color.alpha(beam.getPixel(64, 115)))
        assertEquals(android.util.DisplayMetrics.DENSITY_DEFAULT, beam.density)
    }
}
