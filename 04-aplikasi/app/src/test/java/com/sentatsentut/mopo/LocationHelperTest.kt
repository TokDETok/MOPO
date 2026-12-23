package com.sentatsentut.mopo

import com.sentatsentut.mopo.domain.model.JogjaArea
import com.sentatsentut.mopo.domain.util.LocationHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationHelperTest {

    @Test
    fun haversineSamePointIsZero() {
        val dist = LocationHelper.haversineKm(
            JogjaArea.UGM_POGUNG.centerLat,
            JogjaArea.UGM_POGUNG.centerLng,
            JogjaArea.UGM_POGUNG.centerLat,
            JogjaArea.UGM_POGUNG.centerLng
        )
        assertEquals(0.0, dist, 0.001)
    }

    @Test
    fun haversineUgmToMalioboroIsReasonable() {
        val dist = LocationHelper.haversineKm(
            JogjaArea.UGM_POGUNG.centerLat,
            JogjaArea.UGM_POGUNG.centerLng,
            JogjaArea.MALIOBORO_KOTA.centerLat,
            JogjaArea.MALIOBORO_KOTA.centerLng
        )
        assertTrue("Expected ~3-4 km between UGM and Malioboro, got $dist", dist in 2.5..5.0)
    }

    @Test
    fun diyBoundsCheckWorks() {
        assertTrue(LocationHelper.isInsideDiyBounds(-7.7628, 110.3736))
        assertFalse(LocationHelper.isInsideDiyBounds(-6.2088, 106.8456)) // Jakarta
    }
}
