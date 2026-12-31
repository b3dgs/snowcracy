/*
 * Copyright (C) 2013-2026 Byron 3D Games Studio (www.b3dgs.com) Pierre-Alexandre (contact@b3dgs.com)
 * 
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 * 
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 * 
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package com.b3dgs.snowcracy.traffic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.road.CarPark;
import com.b3dgs.snowcracy.road.RoadDay;
import com.b3dgs.snowcracy.road.RoadMap;
import com.b3dgs.snowcracy.road.RoadState;

/**
 * Test {@link RoadTraffic}, {@link Rush} and {@link Way}.
 */
final class RoadTrafficTest
{
    /** A frame, in seconds. */
    private static final double STEP = 1 / 60.0;
    /** The hour when all come. */
    private static final double MORNING = 9;
    /** An hour of the night. */
    private static final double NIGHT = 2;

    /** The area. */
    private final PisteMap area = TestArea.create(Start.DEVELOPED);
    /** The roads. */
    private final RoadMap map = new RoadMap(area.getEditor().getResort(), area.getTerrain());
    /** The road on the picture. */
    private final Way way = new Way(TestArea.open(area, 640, 400), map);

    /**
     * Create the test.
     */
    RoadTrafficTest()
    {
        super();
    }

    /**
     * Create a day.
     * 
     * @param state The state of the road.
     * @param load How full it is.
     * @param shuttles The shuttles.
     * @return The day.
     */
    private static RoadDay create(RoadState state, double load, int shuttles)
    {
        return new RoadDay(state, 1000, 300, 200, 100, 0, 0, load, 0, 0, 0, 500, shuttles);
    }

    /**
     * Test the road on the picture: its places are in the order of the cars.
     */
    @Test
    void testWay()
    {
        assertFalse(way.isEmpty());
        assertTrue(way.getValley() < way.getTown());
        assertTrue(way.getTown() < way.getEnd());
        final Way.Place place = new Way.Place();
        way.locate(way.getTown(), place);
        final double x = place.x;
        way.locate(way.getEnd(), place);
        assertTrue(Math.abs(place.x - x) > 1);
        assertEquals(1, Math.hypot(place.right, place.down), 1.0E-6);
    }

    /**
     * Test that more vehicles come in the morning than at night, that all stay on the road, and that they are used
     * again.
     */
    @Test
    void testVehicles()
    {
        final RoadTraffic night = new RoadTraffic();
        night.update(STEP);
        assertTrue(night.getVehicles().isEmpty());
        final RoadDay busy = create(RoadState.CLEAR, 1.5, 4);
        night.open(way, Rush.of(busy, true, NIGHT));
        final RoadTraffic morning = new RoadTraffic();
        morning.open(way, Rush.of(busy, true, MORNING));
        assertTrue(morning.getVehicles().size() > 2 * night.getVehicles().size());
        final int[] rows = new int[RoadTraffic.ROWS];
        for (int i = 0; i < 20_000; i++)
        {
            morning.update(STEP);
            for (final Vehicle vehicle : morning.getVehicles())
            {
                assertTrue(vehicle.distance >= 0 && vehicle.distance <= way.getEnd());
                rows[vehicle.row]++;
            }
        }
        assertTrue(rows[RoadTraffic.SHUTTLE] > 0);
        assertEquals(0, rows[RoadTraffic.PLOUGH]);
    }

    /**
     * Test the hours: a queue only in the morning of a jam, a plough on the snow, and no shuttle without any.
     */
    @Test
    void testRush()
    {
        final Rush morning = Rush.of(create(RoadState.SNOWY, 1.5, 0), true, MORNING);
        assertTrue(morning.queue() > 0);
        assertTrue(morning.plough());
        assertTrue(morning.up() > morning.down());
        assertEquals(0, morning.shuttles());
        final Rush evening = Rush.of(create(RoadState.CLEAR, 1.5, 2), true, 17);
        assertEquals(0, evening.queue());
        assertTrue(evening.down() > evening.up());
        assertFalse(evening.plough());
        assertTrue(evening.shuttles() > 0);
        assertEquals(0, Rush.of(create(RoadState.CLEAR, 0.5, 2), true, MORNING).queue());
        assertEquals(Rush.of(create(RoadState.CLEAR, 1.5, 0), false, MORNING).up(),
                     Rush.of(create(RoadState.CLEAR, 0.1, 0), false, MORNING).up());
    }

    /**
     * Test that the car parks are at the places the vehicles stop at.
     */
    @Test
    void testPlaces()
    {
        final Way.Place place = new Way.Place();
        way.locate(way.getValley(), place);
        final double x = place.x;
        final Way.Place other = new Way.Place();
        way.locate(way.getEnd(), other);
        assertTrue(map.getAltitude(CarPark.HEIGHTS) > map.getAltitude(CarPark.VALLEY));
        assertTrue(Math.abs(other.x - x) > 1);
    }
}
