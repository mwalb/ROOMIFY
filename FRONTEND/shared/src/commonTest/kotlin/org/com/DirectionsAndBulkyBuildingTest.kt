package org.com

import org.com.model.Room
import org.com.network.DirectionTravelMode
import org.com.network.RoadDirectionsService
import org.com.ui.formatBulkyUnitChip
import org.com.ui.formatBulkyUnitTitle
import org.com.ui.sortBulkyBuildingRooms
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DirectionsAndBulkyBuildingTest {

    @Test
    fun parseOsrmRoutesJson_extractsAlternativesRoadNamesCoordinatesAndSteps() {
        val sampleJson = """
            {
              "code": "Ok",
              "routes": [
                {
                  "distance": 10500.0,
                  "duration": 1560.0,
                  "geometry": {
                    "type": "LineString",
                    "coordinates": [[39.2687, -6.8196], [39.2550, -6.7950], [39.2403, -6.7740]]
                  },
                  "legs": [
                    {
                      "steps": [
                        {
                          "name": "Kawawa Rd",
                          "distance": 4200.0,
                          "maneuver": { "type": "turn", "modifier": "left" }
                        },
                        {
                          "name": "Bagamoyo Rd",
                          "distance": 6300.0,
                          "maneuver": { "type": "continue", "modifier": "straight" }
                        },
                        {
                          "name": "Destination St",
                          "distance": 0.0,
                          "maneuver": { "type": "arrive" }
                        }
                      ]
                    }
                  ]
                },
                {
                  "distance": 11800.0,
                  "duration": 1680.0,
                  "geometry": {
                    "type": "LineString",
                    "coordinates": [[39.2687, -6.8196], [39.2403, -6.7740]]
                  },
                  "legs": [
                    {
                      "steps": [
                        {
                          "name": "Kigogo Rd",
                          "distance": 11800.0,
                          "maneuver": { "type": "depart" }
                        }
                      ]
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val routes = RoadDirectionsService.parseOsrmRoutesJson(sampleJson)
        assertEquals(2, routes.size)

        val primary = routes[0]
        assertEquals("via Kawawa Rd", primary.summary)
        assertTrue(primary.isFastest)
        assertEquals("26 min", primary.durationText)
        assertEquals("10.5 km", primary.distanceText)
        assertEquals(3, primary.points.size)
        assertEquals(-6.8196, primary.points[0].latitude, 0.0001)
        assertEquals(39.2687, primary.points[0].longitude, 0.0001)
        assertEquals(2, primary.steps.size)
        assertEquals("Turn left onto Kawawa Rd", primary.steps[0].instruction)
        assertEquals("4.2 km", primary.steps[0].distanceText)

        val alt = routes[1]
        assertEquals("via Kigogo Rd", alt.summary)
        assertFalse(alt.isFastest)
        assertEquals("28 min", alt.durationText)
    }

    @Test
    fun parseOsrmRoutesJson_returnsEmptyOnInvalidOrErrorPayload() {
        assertTrue(RoadDirectionsService.parseOsrmRoutesJson("{bad json").isEmpty())
        assertTrue(RoadDirectionsService.parseOsrmRoutesJson("""{"code":"NoRoute","routes":[]}""").isEmpty())
    }

    @Test
    fun buildFallbackDirectRoute_estimatesDrivingAndWalkingSeparately() {
        val drive = RoadDirectionsService.buildFallbackDirectRoute(
            originLat = -6.8196,
            originLng = 39.2687,
            destLat = -6.7740,
            destLng = 39.2403,
            mode = DirectionTravelMode.DRIVING
        )
        val walk = RoadDirectionsService.buildFallbackDirectRoute(
            originLat = -6.8196,
            originLng = 39.2687,
            destLat = -6.7740,
            destLng = 39.2403,
            mode = DirectionTravelMode.WALKING
        )
        assertEquals(2, drive.points.size)
        assertTrue(walk.durationMinutes > drive.durationMinutes)
    }

    @Test
    fun sortBulkyBuildingRooms_usesNaturalNumericUnitOrderingAndStatusPriority() {
        val r10 = Room(id = 10L, unitNumber = "10", floorNumber = 1, status = "AVAILABLE", title = "Mikocheni Plaza - Unit 10")
        val r2 = Room(id = 2L, unitNumber = "2", floorNumber = 1, status = "AVAILABLE", title = "Mikocheni Plaza - Unit 2")
        val r1 = Room(id = 1L, unitNumber = "1", floorNumber = 1, status = "AVAILABLE", title = "Mikocheni Plaza - Studio")
        val rPend = Room(id = 3L, unitNumber = "3", floorNumber = 1, status = "PENDING", title = "Mikocheni Plaza - Unit 3")
        val rRent = Room(id = 4L, unitNumber = "1", floorNumber = 0, status = "RENTED", title = "Mikocheni Plaza - Ground")

        val sorted = sortBulkyBuildingRooms(listOf(r10, rRent, r2, rPend, r1))
        assertEquals(listOf(1L, 2L, 10L, 3L, 4L), sorted.map { it.id })
        assertEquals("Unit 1 • Studio", formatBulkyUnitTitle(r1, 0))
        assertEquals("Unit 2", formatBulkyUnitTitle(r2, 1))
        assertEquals("U-10", formatBulkyUnitChip(r10, 2))
    }
}
