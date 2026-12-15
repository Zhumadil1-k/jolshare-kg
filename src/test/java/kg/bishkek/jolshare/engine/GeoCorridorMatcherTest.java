package kg.bishkek.jolshare.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GeoCorridorMatcherTest {
    private final GeoCorridorMatcher matcher = new GeoCorridorMatcher();

    @Test
    void acceptsPointOnRouteAndRejectsPointOutsidePickupCorridor() {
        var onRoute = matcher.match(42.86, 74.58, 42.85, 74.58, 42.87, 74.58);
        var farAway = matcher.match(42.86, 74.59, 42.85, 74.58, 42.87, 74.58);

        assertTrue(onRoute.withinPickupCorridor());
        assertEquals(0, onRoute.distanceMeters(), 1);
        assertFalse(farAway.withinPickupCorridor());
        assertTrue(farAway.distanceMeters() > 600);
    }

    @Test
    void measuresDistanceToSegmentEndpointsOutsideRouteBounds() {
        var beyondStart = matcher.match(42.849, 74.58, 42.85, 74.58, 42.87, 74.58);
        assertTrue(beyondStart.distanceMeters() > 100);
        assertTrue(beyondStart.distanceMeters() < 120);
    }
}
