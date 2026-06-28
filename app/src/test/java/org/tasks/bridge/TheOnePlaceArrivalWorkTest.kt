package org.tasks.bridge

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.tasks.data.entity.Place
import org.junit.Test

class TheOnePlaceArrivalWorkTest {

    private fun place(id: Long, lat: Double, lng: Double, radius: Int = 250) =
        Place(id = id, name = "p$id", latitude = lat, longitude = lng, radius = radius)

    @Test
    fun `returns null when no places`() {
        assertNull(TheOnePlaceArrivalWork.nearestPlaceWithinRadius(emptyList(), 1.0, 1.0, 100f))
    }

    @Test
    fun `matches a place within the reported radius`() {
        // ~30m north of the place; The One reports a 100m radius.
        val home = place(1, 40.0, -75.0)
        val match = TheOnePlaceArrivalWork.nearestPlaceWithinRadius(
            listOf(home), 40.00027, -75.0, 100f
        )
        assertEquals(1L, match?.id)
    }

    @Test
    fun `ignores a place outside the reported radius`() {
        // ~110m away, radius reported as 100m.
        val home = place(1, 40.0, -75.0)
        val match = TheOnePlaceArrivalWork.nearestPlaceWithinRadius(
            listOf(home), 40.001, -75.0, 100f
        )
        assertNull(match)
    }

    @Test
    fun `falls back to the place radius when none reported`() {
        // ~110m away, no reported radius, place radius is 250m -> matches.
        val home = place(1, 40.0, -75.0, radius = 250)
        val match = TheOnePlaceArrivalWork.nearestPlaceWithinRadius(
            listOf(home), 40.001, -75.0, 0f
        )
        assertEquals(1L, match?.id)
    }

    @Test
    fun `picks the nearest of several candidates`() {
        val near = place(1, 40.00009, -75.0) // ~10m
        val far = place(2, 40.0004, -75.0)   // ~44m
        val match = TheOnePlaceArrivalWork.nearestPlaceWithinRadius(
            listOf(far, near), 40.0, -75.0, 100f
        )
        assertEquals(1L, match?.id)
    }
}
