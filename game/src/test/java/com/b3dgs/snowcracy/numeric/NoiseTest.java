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
 * Test {@link Noise}.
 */
final class NoiseTest
{
    /**
     * Create the test.
     */
    NoiseTest()
    {
        super();
    }

    /**
     * Test that the noise has no jump, stays in its limits and depends on its seed.
     */
    @Test
    void testNoise()
    {
        final Noise noise = new Noise(7);
        double change = 0;
        for (int i = 0; i < 1000; i++)
        {
            final double x = i * 0.37 - 100;
            final double value = noise.getFractal(x, 5.3, 4);
            assertTrue(Math.abs(value) <= 1.5, () -> "Noise " + value);
            assertEquals(value, noise.getFractal(x + 1.0E-6, 5.3, 4), 1.0E-3);
            change += Math.abs(value - new Noise(8).getFractal(x, 5.3, 4));
        }
        assertTrue(change > 100);
        assertEquals(noise.get(3.3, 4.4), new Noise(7).get(3.3, 4.4));
    }

    /**
     * Test that a row at once gives the noise of each of its places, whatever the first one.
     */
    @Test
    void testRow()
    {
        final Noise noise = new Noise(7);
        final double[] sums = new double[200];
        noise.addRow(sums, 0.5, new Noise.Row(-60, 0.07, 3.3, -4.4));
        for (int i = 0; i < sums.length; i++)
        {
            assertEquals(0.5 * noise.get((i - 60) * 0.07 + 3.3, -4.4), sums[i], 1.0E-12);
        }
        noise.addRow(sums, -0.5, new Noise.Row(-60, 0.07, 3.3, -4.4));
        assertEquals(0, sums[42], 1.0E-12);
    }
}
