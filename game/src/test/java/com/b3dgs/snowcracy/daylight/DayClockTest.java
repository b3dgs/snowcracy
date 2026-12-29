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
package com.b3dgs.snowcracy.daylight;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Test {@link DayClock}.
 */
final class DayClockTest
{
    /** The duration of a step, in seconds. */
    private static final double STEP = 1.0 / 60;
    /** The hours of a day. */
    private static final double HOURS = 24;

    /** The clock. */
    private final DayClock clock = new DayClock();
    /** The time of the game, in days. */
    private double days = 320;

    /**
     * Create the test.
     */
    DayClockTest()
    {
        super();
    }

    /**
     * Let the days pass.
     * 
     * @param pace The days in a second.
     * @param seconds The seconds.
     * @return The largest move of the sky in a step, in days.
     */
    private double pass(double pace, double seconds)
    {
        double most = 0;
        for (int i = 0; i < seconds / STEP; i++)
        {
            final double before = clock.getTime();
            days += pace * STEP;
            clock.update(STEP, days);
            final double move = clock.getTime() - before;
            assertTrue(move >= 0, "It never goes back");
            most = Math.max(most, move - Math.floor(move));
        }
        return most;
    }

    /**
     * Test that a day starts at nine in the morning, and that more of it passes in the day than in the night.
     */
    @Test
    void testHours()
    {
        clock.set(days);
        assertEquals(days + 9 / HOURS, clock.getTime(), 0.01);
        clock.set(days + 0.9999);
        assertEquals(days + 1 + 9 / HOURS, clock.getTime(), 0.01);
        double light = 0;
        for (int i = 0; i < 100; i++)
        {
            clock.set(days + i / 100.0);
            final double hour = clock.getTime() * HOURS % HOURS;
            if (hour > 8 && hour < 17)
            {
                light += 1;
            }
        }
        assertEquals(56, light, 3);
    }

    /**
     * Test that the sky follows the days at each speed, and that the night fades when they pass fast.
     */
    @Test
    void testSpeeds()
    {
        clock.set(days);
        assertEquals(1, clock.getDepth());
        double before = 1.01;
        for (final double pace : new double[]
        {
            1 / 8.5, 3 / 8.5, 10 / 8.5
        })
        {
            pass(pace, 5);
            assertTrue(clock.getDepth() < before);
            before = clock.getDepth();
            final DayClock exact = new DayClock();
            exact.set(days);
            assertEquals(exact.getTime(), clock.getTime(), 0.001);
        }
        assertEquals(0.11, clock.getDepth(), 0.01);
        pass(0, 3);
        assertEquals(1, clock.getDepth(), 0.001, "The night comes back when the time stops");
    }

    /**
     * Test that the sky never turns too fast to be followed, and joins the days again.
     */
    @Test
    void testQuiet()
    {
        clock.set(days);
        pass(5, 1);
        // The night of the clock is faster than its mean.
        assertTrue(pass(5, 4) < DayClock.FASTEST * STEP * 1.7);
        assertEquals(days, clock.getTime(), 2.5);
        pass(1 / 8.5, 4);
        final DayClock exact = new DayClock();
        exact.set(days);
        assertEquals(exact.getTime(), clock.getTime(), 0.001);
    }
}
