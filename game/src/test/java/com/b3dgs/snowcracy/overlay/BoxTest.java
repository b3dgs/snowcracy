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
package com.b3dgs.snowcracy.overlay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Test {@link Box}.
 */
final class BoxTest
{
    /**
     * Create the test.
     */
    BoxTest()
    {
        super();
    }

    /**
     * Test the boxes that cover each other.
     */
    @Test
    void testIntersects()
    {
        final Box box = Box.around(10, 10, 5);
        assertTrue(box.intersects(new Box(14, 14, 9, 9)));
        assertFalse(box.intersects(new Box(15, 5, 9, 9)));
        assertEquals(15.0, box.getRight());
        assertEquals(15.0, box.getBottom());
    }

    /**
     * Test the lines that cross a box.
     */
    @Test
    void testIsCrossed()
    {
        final Box box = new Box(10, 10, 10, 10);
        assertTrue(box.isCrossed(0, 0, 30, 30));
        assertTrue(box.isCrossed(12, 12, 13, 13));
        assertTrue(box.isCrossed(15, 0, 15, 12));
        assertTrue(box.isCrossed(0, 15, 30, 16));
        assertFalse(box.isCrossed(0, 0, 30, 5));
        assertFalse(box.isCrossed(0, 15, 15, 31));
        assertFalse(box.isCrossed(15, 0, 31, 15));
    }
}
