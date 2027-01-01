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
package com.b3dgs.snowcracy.resort;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.terrain.MapSettings;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Test {@link ResortPlanner}.
 */
final class ResortPlannerTest
{
    /** The seed of the area of the checks. */
    private static final long SEED = 38;
    /** Its ground. */
    private static final Terrain TERRAIN = new Terrain(MapSettings.of(SEED));
    /** What plans it. */
    private static final ResortPlanner PLANNER = createPlanner(TERRAIN);
    /** Its resort. */
    private static final Resort RESORT = PLANNER.plan();

    /**
     * Create a planner.
     * 
     * @param terrain The ground.
     * @return The planner.
     */
    private static ResortPlanner createPlanner(Terrain terrain)
    {
        return new ResortPlanner(terrain, new Panorama(terrain, 1920, 1200));
    }

    /**
     * Create the test.
     */
    ResortPlannerTest()
    {
        super();
    }

    /**
     * Test that every station and every run is reached from the town, and leads back to it.
     */
    @Test
    void testConnected()
    {
        assertTrue(PLANNER.getNetwork().isConnected());
        assertTrue(RESORT.lifts().size() >= 9);
        assertTrue(RESORT.runs().size() >= RESORT.lifts().size());
    }

    /**
     * Test that the same settings give the same resort.
     */
    @Test
    void testSame()
    {
        final Resort other = createPlanner(new Terrain(MapSettings.of(SEED))).plan();

        assertEquals(RESORT.name(), other.name());
        assertEquals(RESORT.stations(), other.stations());
        assertEquals(RESORT.lifts(), other.lifts());
        assertEquals(RESORT.peaks(), other.peaks());
        assertEquals(RESORT.runs().stream().map(Run::profile).toList(), other.runs().stream().map(Run::profile).toList());
        assertEquals(RESORT.town().buildings(), other.town().buildings());
    }

    /**
     * Test that each lift goes up between two stations.
     */
    @Test
    void testLifts()
    {
        for (final Lift lift : RESORT.lifts())
        {
            final Station from = RESORT.stations().get(lift.from());
            final Station to = RESORT.stations().get(lift.to());
            assertEquals(to.altitude() - from.altitude(), lift.rise(), 1.0);
            assertTrue(lift.rise() > 0);
            assertTrue(lift.length() >= Math.hypot(to.x() - from.x(), to.y() - from.y()) - 1);
        }
    }

    /**
     * Test that each run goes down, has the grade of its steepest slope and starts and ends somewhere.
     */
    @Test
    void testRuns()
    {
        for (final Run run : RESORT.runs())
        {
            final Path path = run.path();
            final int last = path.size() - 1;
            final double top = TERRAIN.getAltitude(path.getX(0) / Terrain.SIZE, path.getY(0) / Terrain.SIZE);
            final double bottom = TERRAIN.getAltitude(path.getX(last) / Terrain.SIZE, path.getY(last) / Terrain.SIZE);
            assertTrue(top > bottom);
            assertEquals(run.grade().isRoute() ? Grade.ROUTE : Grade.of(run.profile().steepestSlope()), run.grade());
            assertTrue(run.profile().climb() < 15, () -> "Climb " + run.profile().climb());
            for (final RunEnd end : List.of(run.start(), run.end()))
            {
                assertTrue(end.station() == RunEnd.NONE ^ end.run() == RunEnd.NONE);
                assertTrue(end.station() < RESORT.stations().size());
                assertTrue(end.run() < RESORT.runs().size());
            }
        }
    }

    /**
     * Test that no building is in the lake or on another one.
     */
    @Test
    void testTown()
    {
        final List<Building> buildings = RESORT.town().buildings();
        assertTrue(buildings.size() > 30);
        for (int i = 0; i < buildings.size(); i++)
        {
            final Building building = buildings.get(i);
            assertFalse(TERRAIN.isLake(building.x() / Terrain.SIZE, building.y() / Terrain.SIZE));
            for (final Building other : buildings.subList(i + 1, buildings.size()))
            {
                assertTrue(Math.hypot(other.x() - building.x(), other.y() - building.y()) > 5);
            }
        }
    }

    /**
     * Test that the town grows with its beds, from its middle, and past the one of a whole resort.
     */
    @Test
    void testTownGrowth()
    {
        for (long seed = 38; seed < 42; seed++)
        {
            final List<Building> buildings = createPlanner(new Terrain(MapSettings.of(seed))).planTown().town().buildings();
            long previous = buildings.stream().filter(building -> building.beds() == 0).count();
            assertTrue(previous < buildings.size() / 2);
            for (final int beds : new int[]
            {
                1140, 2500, 4140, 6000
            })
            {
                final long count = buildings.stream().filter(building -> building.beds() <= beds).count();
                assertTrue(count > previous, count + " buildings with " + beds + " beds, " + previous + " with less");
                previous = count;
            }
        }
    }

    /**
     * Test that some resorts have ski routes or cross-country ski trails, not all: the ground decides. Skiers reach each
     * route and come back, it is steep, and each trail is a gentle loop.
     */
    @Test
    void testRoutesAndTrails()
    {
        final Set<List<Boolean>> kinds = new HashSet<>();
        for (final long seed : new long[]
        {
            1, 2, 3, 8
        })
        {
            final Resort resort = createPlanner(new Terrain(MapSettings.of(seed))).plan();
            final List<Run> routes = resort.runs().stream().filter(run -> run.grade().isRoute()).toList();
            kinds.add(List.of(Boolean.valueOf(routes.isEmpty()), Boolean.valueOf(resort.trails().isEmpty())));

            assertTrue(routes.size() <= 2);
            assertTrue(resort.trails().size() <= 2);
            assertEquals(0, new Access(resort).countUnlinked());
            for (final Run route : routes)
            {
                assertTrue(route.profile().drop() >= 250, () -> "Drop " + route.profile().drop());
                assertTrue(route.profile().steepestSlope() > Grade.RED.getSteepest());
            }
            for (final NordicTrail trail : resort.trails())
            {
                final Path path = trail.path();
                assertTrue(path.getPoint(0).isSame(path.getPoint(path.size() - 1)));
                assertTrue(trail.length() >= 1000 && trail.climb() < 0.012 * trail.length(), () -> "Climb " + trail.climb());
            }
            final Set<Text> names = new HashSet<>();
            resort.runs().forEach(run -> names.add(run.name()));
            resort.trails().forEach(trail -> names.add(trail.name()));
            assertEquals(resort.runs().size() + resort.trails().size(), names.size());
        }
        assertEquals(4, kinds.size(), "Routes, trails, both and neither");
    }

    /**
     * Test that a hard area still gives a resort whose parts are all reached.
     */
    @Test
    void testHardArea()
    {
        final ResortPlanner planner = createPlanner(new Terrain(new MapSettings(102, 1500, 130, 0, 0, 0, Exposure.SOUTH)));
        final Resort resort = planner.plan();

        assertTrue(planner.getNetwork().isConnected());
        assertFalse(resort.stations().isEmpty());
    }
}
