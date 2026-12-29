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
package com.b3dgs.snowcracy.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Test {@link SnowLines}.
 */
final class SnowLinesTest
{
    /** The lines of the checks. */
    private final SnowLines lines = new SnowLines(1000, 1200, 1600, 1400);

    /**
     * Create the test.
     */
    SnowLinesTest()
    {
        super();
    }

    /**
     * Test the altitude on each side and on flat ground.
     */
    @Test
    void testGet()
    {
        assertEquals(1000, lines.get(1, 0), 1.0E-6);
        assertEquals(1600, lines.get(-1, 0), 1.0E-6);
        assertEquals(1200, lines.get(0, 1), 1.0E-6);
        assertEquals(1400, lines.get(0, -1), 1.0E-6);
        assertEquals(1300, lines.get(0, 0), 1.0E-6);
    }

    /**
     * Test that a small change is not seen, and that a large one is on any side.
     */
    @Test
    void testFar()
    {
        assertFalse(lines.isFar(lines));
        assertFalse(lines.isFar(new SnowLines(1010, 1210, 1590, 1390)));
        assertTrue(lines.isFar(new SnowLines(1020, 1200, 1600, 1400)));
        assertTrue(lines.isFar(new SnowLines(1000, 1220, 1600, 1400)));
        assertTrue(lines.isFar(new SnowLines(1000, 1200, 1620, 1400)));
        assertTrue(lines.isFar(new SnowLines(1000, 1200, 1600, 1420)));
    }
}
