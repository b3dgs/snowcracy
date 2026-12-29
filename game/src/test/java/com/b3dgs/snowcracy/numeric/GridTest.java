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
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Test {@link Grid}.
 */
final class GridTest
{
    /**
     * Create the test.
     */
    GridTest()
    {
        super();
    }

    /**
     * Test the values read between the cells, on the cells and out of the grid.
     */
    @Test
    void testSample()
    {
        final Grid grid = new Grid(2, 2, new float[]
        {
            0, 10, 20, 30
        });
        assertEquals(15.0, grid.sample(0.5, 0.5), 1.0E-3);
        assertEquals(5.0, grid.sample(0.5, 0), 1.0E-3);
        assertEquals(0.0, grid.sample(-4, -4), 1.0E-3);
        assertEquals(30.0, grid.sample(9, 9), 1.0E-2);
    }

    /**
     * Test that a blur keeps the mean and lowers the tops, and that a resize keeps a slope.
     */
    @Test
    void testBlurAndResize()
    {
        final float[] values = new float[21 * 21];
        values[10 * 21 + 10] = 100;
        final Grid blurred = new Grid(21, 21, values).blur(2);
        double sum = 0;
        for (final float value : blurred.getValues())
        {
            sum += value;
        }
        assertEquals(100.0, sum, 0.1);
        assertTrue(blurred.sample(10, 10) < 20);

        final float[] slope = new float[8 * 8];
        for (int i = 0; i < slope.length; i++)
        {
            slope[i] = (float) (i % 8);
        }
        final Grid large = new Grid(8, 8, slope).resize(29);
        assertEquals(29, large.getWidth());
        assertEquals(3.5, large.sample(14, 14), 0.1);
    }
}
