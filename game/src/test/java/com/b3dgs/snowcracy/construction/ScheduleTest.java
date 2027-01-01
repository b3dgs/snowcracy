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
package com.b3dgs.snowcracy.construction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * Test {@link Schedule} and {@link Progress}.
 */
final class ScheduleTest
{
    /** The works. */
    private final Schedule<String> schedule = new Schedule<>();

    /**
     * Create the test.
     */
    ScheduleTest()
    {
        super();
    }

    /**
     * Test that works go on side by side, and that each one ends after its own days.
     */
    @Test
    void testPass()
    {
        final Map<String, Integer> needed = Map.of("run", 2, "lift", 3);
        assertEquals(Set.of(), schedule.pass(needed, true));
        assertEquals(1, schedule.getDone("run"));
        assertEquals(Set.of("run"), schedule.pass(needed, true));
        assertFalse(schedule.isStarted("run"));
        assertEquals(Set.of("lift"), schedule.pass(Map.of("lift", 3), true));
        assertTrue(schedule.isEmpty());
    }

    /**
     * Test that nothing new starts out of the works season, while what is started goes on.
     */
    @Test
    void testSeason()
    {
        schedule.pass(Map.of("lift", 2), true);
        assertEquals(Set.of("lift"), schedule.pass(Map.of("lift", 2, "run", 1), false));
        assertEquals(0, schedule.getDone("run"));
    }

    /**
     * Test that what is not planned any more starts again from nothing.
     */
    @Test
    void testGivenUp()
    {
        schedule.pass(Map.of("lift", 5), true);
        schedule.pass(Map.of(), true);
        assertFalse(schedule.isStarted("lift"));
    }

    /**
     * Test what is told of a work.
     */
    @Test
    void testProgress()
    {
        assertFalse(new Progress(0, 4).isStarted());
        assertEquals(0.25, new Progress(1, 4).getShare());
        assertEquals(3, new Progress(1, 4).getLeft());
        assertEquals(1, new Progress(9, 4).getShare());
        assertEquals(1, new Progress(9, 4).getLeft());
    }
}
