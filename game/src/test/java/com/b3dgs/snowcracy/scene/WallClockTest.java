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
package com.b3dgs.snowcracy.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

/**
 * Test {@link WallClock}.
 */
final class WallClockTest
{
    /** The minutes of a day. */
    private static final int DAY = 24 * 60;

    /**
     * Create the test.
     */
    WallClockTest()
    {
        super();
    }

    /**
     * Test that the clock is right at once, then looked at once in a second.
     */
    @Test
    void testUpdate()
    {
        final AtomicInteger source = new AtomicInteger(59);
        final WallClock clock = new WallClock(source::get);
        assertEquals(59, clock.getMinute());
        source.set(60);
        clock.update(0.5);
        assertEquals(59, clock.getMinute());
        clock.update(0.5);
        assertEquals(60, clock.getMinute());
    }

    /**
     * Test the clock of the system.
     */
    @Test
    void testSystem()
    {
        final int minute = new WallClock().getMinute();
        assertTrue(minute >= 0 && minute < DAY);
    }
}
