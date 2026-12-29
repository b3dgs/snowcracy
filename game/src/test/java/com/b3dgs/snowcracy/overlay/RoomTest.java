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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Test {@link Room}.
 */
final class RoomTest
{
    /**
     * Create the test.
     */
    RoomTest()
    {
        super();
    }

    /**
     * Test that a place is free on the picture until it is taken.
     */
    @Test
    void testIsFree()
    {
        final Room room = new Room(100, 50);
        final Box box = new Box(10, 10, 20, 20);
        assertTrue(room.isFree(box));
        assertFalse(room.isFree(new Box(0, 10, 20, 20)));
        assertFalse(room.isFree(new Box(85, 10, 20, 20)));
        assertFalse(room.isFree(new Box(10, 35, 20, 20)));

        room.take(List.of(box));
        assertFalse(room.isFree(new Box(25, 25, 20, 20)));
        assertTrue(room.isFree(new Box(40, 25, 20, 20)));
    }
}
