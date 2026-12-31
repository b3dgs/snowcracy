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
package com.b3dgs.snowcracy.parklife;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.snowpark.Feature;
import com.b3dgs.snowcracy.snowpark.Fixture;
import com.b3dgs.snowcracy.snowpark.ParkDay;
import com.b3dgs.snowcracy.snowpark.ParkEditor;
import com.b3dgs.snowcracy.snowpark.ParkPlan;
import com.b3dgs.snowcracy.snowpark.TestPark;
import com.b3dgs.snowcracy.townlife.Moment;
import com.b3dgs.snowcracy.visitors.Visitors;

/**
 * Test {@link ParkLife}, {@link Rider}, {@link Way} and {@link Profile}.
 */
final class ParkLifeTest
{
    /** The duration of a step, in seconds. */
    private static final double STEP = 1.0 / 60;
    /** Many people. */
    private static final int CROWD = 1000;

    /** The area. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** Its days. */
    private final Season season = TestArea.createSeason(map, true);
    /** The park. */
    private final ParkEditor park = TestPark.create(map.getEditor().getResort());
    /** The people of the day. */
    private final Visitors visitors = season.getVisitors();
    /** The moment. */
    private final Moment moment = new Moment();
    /** The riders. */
    private final ParkLife life = new ParkLife(1);

    /**
     * Create the test.
     */
    ParkLifeTest()
    {
        super();
    }

    /**
     * Get a day of the park.
     * 
     * @param people The people who ride.
     * @param depth The snow.
     * @return The day.
     */
    private ParkDay getDay(int people, double depth)
    {
        final ParkDay day = new ParkDay(park, true, depth, 0);
        day.setRiders(people);
        return day;
    }

    /**
     * Test that the riders are spread over the whole park as soon as it is seen, the farthest first, and that nobody
     * comes to a closed one.
     */
    @Test
    void testSpread()
    {
        final ParkDay day = getDay(CROWD, 200);
        life.look();
        life.update(day, park.getPlan(), moment, visitors, 0);
        assertTrue(life.getCount() > ParkLife.MOST / 2, () -> life.getCount() + " riders");
        assertTrue(life.getCount() <= ParkLife.MOST);
        final int[] parts = new int[4];
        for (int i = 0; i < life.getCount(); i++)
        {
            assertTrue(i == 0 || life.get(i - 1).getDepth() <= life.get(i).getDepth());
            final double share = life.get(i).getX() / ParkPlan.LENGTH;
            parts[(int) Math.max(0, Math.min(3, share * 4))]++;
        }
        for (final int part : parts)
        {
            assertTrue(part > 0, () -> List.of(parts[0], parts[1], parts[2], parts[3]).toString());
        }

        life.look();
        life.update(new ParkDay(park, false, 0, 0), park.getPlan(), moment, visitors, 0);
        assertEquals(0, life.getCount());
        assertEquals(0, ParkLife.getCount(0));
        assertTrue(ParkLife.getCount(1) > 0);
        assertEquals(ParkLife.MOST, ParkLife.getCount(CROWD));
    }

    /**
     * Test that a time that is stopped stops the riders.
     */
    @Test
    void testPause()
    {
        final ParkDay day = getDay(CROWD, 200);
        life.look();
        life.update(day, park.getPlan(), moment, visitors, 1);
        final double x = life.get(0).getX();
        life.update(day, park.getPlan(), moment, visitors, 1);
        assertEquals(x, life.get(0).getX());
    }

    /**
     * Test that each open feature is ridden, that a closed one is not, and that nobody goes through one beside its line.
     */
    @Test
    void testFeatures()
    {
        final Map<Feature, Integer> ridden = new EnumMap<>(Feature.class);
        final ParkDay day = getDay(CROWD, TestPark.RULES.get(Feature.HALFPIPE).snow() - 1);
        final RandomSource random = new RandomSource(5);
        final Rider[] riders = new Rider[10];
        for (int i = 0; i < riders.length; i++)
        {
            riders[i] = new Rider(random, -8, 15 + i * 2.0);
        }
        for (int i = 0; i < 60 * 60 * 5; i++)
        {
            final Rider rider = riders[i % riders.length];
            rider.update(day.getOpen(), park.getPlan().fixtures(), true, 0.5, STEP * riders.length);
            final Fixture under = park.getPlan().get((int) Math.floor(rider.getX() / ParkPlan.CELL),
                                                     (int) Math.floor(rider.getY() / ParkPlan.CELL));
            if (rider.isThere() && under != null)
            {
                ridden.merge(under.feature(), Integer.valueOf(1), Integer::sum);
            }
            assertTrue(rider.getPose() >= 0 && rider.getLook() < Rider.LOOKS);
            assertTrue(rider.getHeight() >= rider.getGround() - 0.01, "It is over the snow");
        }
        for (final Feature feature : Feature.values())
        {
            assertEquals(feature != Feature.HALFPIPE, ridden.containsKey(feature), feature + " " + ridden);
        }
    }

    /**
     * Test that the halfpipe is ridden from wall to wall.
     */
    @Test
    void testPipe()
    {
        final ParkEditor pipe = new ParkEditor(TestArea.TERRAIN, TestPark.RULES, map.getEditor()::getResort);
        pipe.place(TestPark.find(pipe, map.getEditor().getResort(), 0));
        pipe.add(new Fixture(Feature.HALFPIPE, 8, 3));
        final Rider rider = new Rider(new RandomSource(3), -8, 25);
        double low = ParkPlan.ROWS * ParkPlan.CELL;
        double far = 0;
        double top = 0;
        for (int i = 0; i < 60 * 200; i++)
        {
            rider.update(pipe.getPlan().fixtures(), pipe.getPlan().fixtures(), true, 1, STEP);
            if (rider.isThere() && rider.getX() > 45 && rider.getX() < 105)
            {
                low = Math.min(low, rider.getY());
                far = Math.max(far, rider.getY());
                top = Math.max(top, rider.getHeight());
            }
        }
        assertTrue(far - low > 10, "From " + low + " to " + far);
        assertTrue(top > 4, "Over the edge: " + top);
    }
}
