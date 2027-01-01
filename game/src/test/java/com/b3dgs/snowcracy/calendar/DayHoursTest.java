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
package com.b3dgs.snowcracy.calendar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Test {@link DayHours}.
 */
final class DayHoursTest
{
    /** A day. */
    private static final int DAY = 320;
    /** The steps of a thousand in the nine hours from eight to seventeen. */
    private static final int DAY_SHARE = 375;

    /**
     * Create the test.
     */
    DayHoursTest()
    {
        super();
    }

    /**
     * Test that a day starts at nine exactly, goes on without a jump, and that its night lasts as long as on a clock.
     */
    @Test
    void testDay()
    {
        assertEquals(DayHours.OPENING * DayHours.MINUTES, DayHours.getMinute(DAY));
        assertEquals(DayHours.OPENING * DayHours.MINUTES, DayHours.getMinute(DAY + 1));
        assertEquals(DAY + 1 + 9.0 / DayHours.HOURS, DayHours.getTime(DAY + 1 - 1e-9), 1e-6);
        double before = DayHours.getTime(DAY);
        int light = 0;
        for (int i = 1; i <= 1000; i++)
        {
            final double time = DayHours.getTime(DAY + i / 1000.0);
            assertTrue(time > before);
            before = time;
            final int minute = DayHours.getMinute(DAY + i / 1000.0);
            assertTrue(minute >= 0 && minute < DayHours.HOURS * DayHours.MINUTES);
            light += minute >= 8 * DayHours.MINUTES && minute < 17 * DayHours.MINUTES ? 1 : 0;
        }
        assertTrue(Math.abs(light - DAY_SHARE) <= 1, () -> "The nine hours last as long as on a clock");
    }

    /**
     * Test that an hour is found in the day, also after midnight.
     */
    @Test
    void testPassed()
    {
        for (int hour = DayHours.OPENING + 1; hour < DayHours.OPENING + DayHours.HOURS; hour++)
        {
            final double passed = DayHours.getPassed(hour);
            assertTrue(passed > 0 && passed < 1);
            assertEquals(hour, DayHours.getTime(passed) * DayHours.HOURS, 1e-5);
        }
    }
}
