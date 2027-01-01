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
     * @param flying Whether they fly by.
     */
    private void pass(double pace, double seconds, boolean flying)
    {
        for (int i = 0; i < seconds / STEP; i++)
        {
            days += pace * STEP;
            clock.update(STEP, days, flying);
        }
    }

    /**
     * Test that a day starts at nine in the morning, and that the sky follows the hours with whole nights.
     */
    @Test
    void testHours()
    {
        clock.set(days);
        assertEquals(days + 9 / HOURS, clock.getTime(), 0.0001);
        pass(1 / HOURS, 15, false);
        assertEquals(Math.floor(days) + 1, clock.getTime(), 0.001, "Midnight");
        assertEquals(1, clock.getDepth());
    }

    /**
     * Test that nothing blinks when the days fly by: the sky stands still while the light goes to the middle of the day
     * once, then comes back to the hour.
     */
    @Test
    void testFlying()
    {
        clock.set(days + 0.6);
        days += 0.6;
        final double before = clock.getTime();
        double depth = clock.getDepth();
        for (int i = 0; i < 120; i++)
        {
            pass(30, STEP, true);
            assertEquals(before, clock.getTime());
            assertTrue(clock.getDepth() <= depth);
            depth = clock.getDepth();
        }
        assertEquals(0, depth);
        days = Math.floor(days);
        pass(0, 2, false);
        assertEquals(days + 9 / HOURS, clock.getTime(), 0.0001);
        assertEquals(1, clock.getDepth());
    }
}
