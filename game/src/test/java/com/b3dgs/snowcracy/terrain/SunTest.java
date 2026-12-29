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

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Test {@link Sun}.
 */
final class SunTest
{
    /**
     * Create the test.
     */
    SunTest()
    {
        super();
    }

    /**
     * Test that the light comes from the south: it is on the side of the picture where the south is.
     */
    @Test
    void testSide()
    {
        assertTrue(Sun.of(Exposure.EAST, 1).x() < 0, "The south is on the left when the ground faces the east");
        assertTrue(Sun.of(Exposure.WEST, 1).x() > 0, "The south is on the right when the ground faces the west");
    }
}
