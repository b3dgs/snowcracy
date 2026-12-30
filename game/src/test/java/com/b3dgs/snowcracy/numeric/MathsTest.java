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
package com.b3dgs.snowcracy.numeric;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Test {@link Maths}.
 */
final class MathsTest
{
    /**
     * Create the test.
     */
    MathsTest()
    {
        super();
    }

    /**
     * Test the functions that keep a value in limits.
     */
    @Test
    void testLimits()
    {
        assertEquals(1.0, Maths.clamp(3.0, 0, 1));
        assertEquals(0, Maths.clamp(-3, 0, 5));
        assertEquals(0.0, Maths.smooth(2, 4, 1));
        assertEquals(0.5, Maths.smooth(2, 4, 3), 1.0E-9);
        assertEquals(1.0, Maths.smooth(2, 4, 9));
        assertEquals(2.5, Maths.mix(2, 4, 0.25), 1.0E-9);
    }

    /**
     * Test the functions of angles, in radians.
     */
    @Test
    void testAngles()
    {
        assertEquals(0.0, Maths.sin(Math.PI), 1.0E-6);
        assertEquals(-1.0, Maths.cos(Math.PI), 1.0E-6);
        assertEquals(Math.PI / 2, Maths.angle(1, 0), 1.0E-9);
        assertEquals(0.2, Maths.turn(Math.PI - 0.1, 0.1 - Math.PI), 1.0E-9);
        assertEquals(5.0, Maths.length(3, 4));
    }

    /**
     * Test that a value is rounded as a cast does.
     */
    @Test
    void testRound()
    {
        assertEquals(0.1F, Maths.round(0.1));
        assertEquals(16777216F, Maths.round(16777217.0));
        assertEquals(-1.5F, Maths.round(-1.5));
    }
}
