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
package com.b3dgs.snowcracy.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.snowcracy.economy.Entry;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.operation.Automation;
import com.b3dgs.snowcracy.road.CarPark;
import com.b3dgs.snowcracy.road.RoadAccess;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * Test the road, the car parks and the shuttles in the days of a {@link Season}.
 */
final class SeasonRoadTest
{
    /** A part of a day at the highest speed, in seconds. */
    private static final double STEP = 0.4;

    /** The area with a resort. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** Its days. */
    private final Season season = TestArea.createSeason(map, true);
    /** The road. */
    private final RoadAccess road = season.getRoad();

    /**
     * Create the test.
     */
    SeasonRoadTest()
    {
        super();
    }

    /**
     * Let the time run until it stops by itself.
     */
    private void run()
    {
        season.setSpeed(2);
        while (!season.isPaused())
        {
            season.update(STEP, true);
        }
    }

    /**
     * Test that a car park is paid and built with the works, that its shuttles are paid each day, and that those who
     * did not come are in the report.
     */
    @Test
    void testValley()
    {
        final long free = season.getFree();
        assertTrue(season.getRoad().change(CarPark.VALLEY, 4));
        final long price = road.getPlanned();
        assertTrue(price > 0);
        assertEquals(free - price, season.getFree());
        assertEquals(0, road.getBuilt(CarPark.VALLEY));
        run();
        assertEquals(400, road.getBuilt(CarPark.VALLEY));
        assertEquals(0, road.getPlanned());
        assertEquals(0, season.getBudget().getCurrent().get(Entry.SHUTTLES));

        long shuttles = 0;
        int away = 0;
        int day = season.getDate().number();
        season.setSpeed(2);
        while (!season.isPaused())
        {
            season.update(STEP, true);
            if (season.getDate().number() != day && season.isWinter())
            {
                day = season.getDate().number();
                shuttles += road.getDay().shuttles();
                away += road.getDay().getAway();
                final int skiing = season.getVisitors().getSummary().getDayVisitors();
                assertTrue(Math.abs(road.getDay().getPeople() - skiing) <= 5, "Those who came up are those who ski");
            }
        }
        assertTrue(shuttles > 0);
        assertTrue(season.getBudget().getLast().get(Entry.SHUTTLES) >= shuttles * road.getRules().shuttle().price());
        assertTrue(season.getReport().getTurned() + season.getReport().getRefused() >= away);
    }

    /**
     * Test that the shuttles start from those of the game when the player takes them.
     */
    @Test
    void testManual()
    {
        run();
        season.toggle(Automation.SHUTTLES);
        assertEquals(road.getDay().shuttles(), road.getShuttles());
        road.changeShuttles(2);
        final int chosen = road.getShuttles();
        season.setSpeed(2);
        for (int i = 0; i < 10; i++)
        {
            season.update(STEP, true);
        }
        assertEquals(chosen, road.getDay().shuttles());
    }

    /**
     * Test that the road goes on as it was from a saved game, and that one saved before has no car park.
     */
    @Test
    void testSaved()
    {
        season.getRoad().change(CarPark.VALLEY, 2);
        run();
        season.getRoad().change(CarPark.VALLEY, 1);
        season.setSpeed(2);
        for (int i = 0; i < 20; i++)
        {
            season.update(STEP, true);
        }
        final StateWriter file = new StateWriter();
        season.write(file);
        final Season other = TestArea.createSeason(TestArea.create(Start.DEVELOPED), true);
        other.read(new StateReader(new JsonReader().read(file.end(), "test").asObject()));
        assertEquals(road.getDay(), other.getRoad().getDay());
        assertEquals(200, other.getRoad().getBuilt(CarPark.VALLEY));
        assertEquals(300, other.getRoad().getPlanned(CarPark.VALLEY));
        assertFalse(other.getRules().calendar().works().contains(other.getDate()));
    }
}
