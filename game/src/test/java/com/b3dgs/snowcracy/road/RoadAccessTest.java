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
package com.b3dgs.snowcracy.road;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.season.SeasonRules;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Test {@link RoadAccess}, {@link RoadRules} and how the cars of a morning are shared.
 */
final class RoadAccessTest
{
    /** What the road follows. */
    private static final RoadRules RULES = SeasonRules.load(Game.createResources()).road();
    /** The places of a whole town. */
    private static final int TOWN = 4000;

    /** The area. */
    private final PisteMap area = TestArea.create(Start.DEVELOPED);
    /** The roads. */
    private final RoadMap map = new RoadMap(area.getEditor().getResort(), area.getTerrain());
    /** Whether the game sends the shuttles. */
    private boolean automatic = true;
    /** The access. */
    private final RoadAccess road = new RoadAccess(RULES, map, () -> automatic);

    /**
     * Create the test.
     */
    RoadAccessTest()
    {
        super();
    }

    /**
     * Create a morning where nobody changes of week.
     * 
     * @param state The state of the road.
     * @param day Those who want to come for the day.
     * @param parked The places of the town.
     * @return The morning.
     */
    private static Morning create(RoadState state, double day, int parked)
    {
        return new Morning(state, day, 0, 0, parked, 0, 0, true, false);
    }

    /**
     * Test that few people come without any queue, and that nobody is lost on the way with many of them.
     */
    @Test
    void testQueue()
    {
        assertEquals(500, road.open(create(RoadState.CLEAR, 500, TOWN)));
        assertEquals(0, road.getDay().getAway());
        assertEquals(0, road.getDay().delay());
        assertEquals(1, road.getMark());
        assertFalse(road.getDay().isJam());

        double delay = 0;
        for (int people = 2000; people <= TOWN; people += 500)
        {
            final int come = road.open(create(RoadState.CLEAR, people, TOWN));
            assertTrue(Math.abs(people - come - road.getDay().getAway()) <= 2);
            assertTrue(road.getDay().delay() > delay);
            delay = road.getDay().delay();
        }
        assertTrue(road.getDay().isJam());
        assertTrue(road.getDay().turned() > 0);
        assertTrue(road.getMark() < 1);
    }

    /**
     * Test that the worse the road is, the fewer come.
     */
    @Test
    void testStates()
    {
        final int clear = road.open(create(RoadState.CLEAR, 1500, TOWN));
        final int snowy = road.open(create(RoadState.SNOWY, 1500, TOWN));
        final int buried = road.open(create(RoadState.BURIED, 1500, TOWN));
        assertTrue(clear > snowy);
        assertTrue(snowy > buried);
        assertTrue(buried > 0);
    }

    /**
     * Let the works go on until they are finished.
     */
    private void finish()
    {
        while (road.getPlanned() > 0)
        {
            road.pass(true);
        }
        assertFalse(road.isWorking());
    }

    /**
     * Test how long the works of a car park last, and that they go on after the works season once started.
     */
    @Test
    void testWorks()
    {
        assertNull(road.getProgress(CarPark.VALLEY));
        road.change(CarPark.VALLEY, 5);
        assertFalse(road.pass(false));
        assertFalse(road.getProgress(CarPark.VALLEY).isStarted());
        final int days = road.getProgress(CarPark.VALLEY).days();
        assertEquals(5, days);
        road.pass(true);
        final StateWriter file = new StateWriter();
        road.write(file);
        final RoadAccess again = new RoadAccess(RULES, map, () -> automatic);
        again.read(new StateReader(new JsonReader().read(file.end(), "test").asObject()));
        assertEquals(1, again.getProgress(CarPark.VALLEY).done());
        for (int i = 1; i < days - 1; i++)
        {
            assertFalse(again.pass(false));
            assertEquals(0, again.getBuilt(CarPark.VALLEY));
        }
        assertTrue(again.pass(false));
        assertEquals(500, again.getBuilt(CarPark.VALLEY));
    }

    /**
     * Test that those without a place do not come, and that a car park away from the town takes them.
     */
    @Test
    void testPlaces()
    {
        assertEquals(300, road.open(create(RoadState.CLEAR, 800, 300)));
        assertEquals(500, road.getDay().refused());

        assertTrue(road.change(CarPark.VALLEY, 5));
        assertEquals(500, road.getPlanned(CarPark.VALLEY));
        assertEquals(0, road.getBuilt(CarPark.VALLEY));
        finish();
        assertEquals(800, road.open(create(RoadState.CLEAR, 800, 300)));
        assertEquals(500, road.getDay().getPeople(CarPark.VALLEY));
        assertEquals(500, road.getDay().riders());
        assertEquals(Math.ceil(500.0 / RULES.shuttle().getPeople()), road.getDay().shuttles());
        assertEquals(Math.round(road.getDay().shuttles() * RULES.shuttle().price()), road.getCost());
    }

    /**
     * Test that the car park of the valley empties the road when many come.
     */
    @Test
    void testRelief()
    {
        final int before = road.open(create(RoadState.CLEAR, 3000, TOWN));
        final double queue = road.getDay().delay();
        road.change(CarPark.VALLEY, 10);
        finish();
        assertTrue(road.open(create(RoadState.CLEAR, 3000, TOWN)) > before);
        assertTrue(road.getDay().delay() < queue);
    }

    /**
     * Test the shuttles of the player: nobody parks in the valley without any, and few of them make people wait.
     */
    @Test
    void testShuttles()
    {
        road.change(CarPark.VALLEY, 6);
        finish();
        automatic = false;
        road.changeShuttles(-1);
        assertEquals(0, road.getShuttles());
        road.open(create(RoadState.CLEAR, 600, 0));
        assertEquals(0, road.getDay().valley());
        assertEquals(600, road.getDay().refused());

        road.changeShuttles(2);
        road.open(create(RoadState.CLEAR, 600, 0));
        final double wait = road.getDay().waiting();
        final double mark = road.getMark();
        assertTrue(wait > 0);
        road.changeShuttles(2);
        road.open(create(RoadState.CLEAR, 600, 0));
        assertEquals(0, road.getDay().waiting());
        assertTrue(road.getMark() > mark);

        road.changeShuttles(1000);
        assertEquals(RULES.shuttle().most(), road.getShuttles());
    }

    /**
     * Test that all the skiers go up when only the lift near the car park on the heights runs, by shuttle for those who
     * have no place there.
     */
    @Test
    void testHeights()
    {
        road.change(CarPark.HEIGHTS, 3);
        finish();
        road.open(new Morning(RoadState.CLEAR, 500, 0, 200, TOWN, 0, 0, false, true));
        assertEquals(300, road.getDay().heights());
        assertEquals(200, road.getDay().town());
        assertEquals(400, road.getDay().riders());
        assertEquals(1, road.getShuttleMark());
    }

    /**
     * Test why a car park cannot change.
     */
    @Test
    void testProblems()
    {
        assertEquals(ParkProblem.EMPTY, road.check(CarPark.VALLEY, -1));
        assertEquals(ParkProblem.FULL, road.check(CarPark.HEIGHTS, 1000));
        road.setPurse(cost -> cost < RULES.getPrice(CarPark.VALLEY, RULES.step()));
        assertEquals(ParkProblem.MONEY, road.check(CarPark.VALLEY, 1));
        assertFalse(road.change(CarPark.VALLEY, 1));
        road.setPurse(cost -> true);
        assertTrue(road.change(CarPark.VALLEY, 1));
        assertEquals(RULES.getPrice(CarPark.VALLEY, RULES.step()), road.getPlanned());
        assertEquals(0, road.getValue());
        finish();
        assertEquals(0, road.getPlanned());
        assertEquals(RULES.getPrice(CarPark.VALLEY, RULES.step()), road.getValue());
        road.setWorks(() -> false);
        assertEquals(ParkProblem.BUILT, road.check(CarPark.VALLEY, -1));
        road.setWorks(() -> true);
        assertTrue(road.change(CarPark.VALLEY, -1));
        assertEquals(0, road.getBuilt(CarPark.VALLEY));
    }

    /**
     * Test the roads of the area: from the edge of the map up to the town, then up to the heights.
     */
    @Test
    void testMap()
    {
        assertTrue(map.has(CarPark.VALLEY));
        assertTrue(map.has(CarPark.HEIGHTS));
        final double town = area.getTerrain()
                                .getAltitude(map.getTown().x() / Terrain.SIZE,
                                             map.getTown().y() / Terrain.SIZE);
        assertTrue(map.getAltitude(CarPark.VALLEY) < town + 50);
        assertTrue(map.getAltitude(CarPark.HEIGHTS) > town + 100);
        assertTrue(map.getLot(CarPark.VALLEY) < map.getRoad(CarPark.VALLEY).size());
        assertEquals(RoadMap.NOWHERE, map.findEntrance(area.getEditor().getResort(), 0));
    }
}
