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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.numeric.Pause;

/**
 * Test {@link Drainage}.
 */
final class DrainageTest
{
    /**
     * Create the test.
     */
    DrainageTest()
    {
        super();
    }

    /**
     * Test that the water of every cell goes down to an outlet, out of the hollows too.
     */
    @Test
    void testWaterReachesOutlet()
    {
        final int side = 32;
        final RandomSource random = new RandomSource(3);
        final float[] heights = new float[side * side];
        final boolean[] outlets = new boolean[side * side];
        for (int i = 0; i < heights.length; i++)
        {
            heights[i] = (float) random.nextDouble() * 100;
            outlets[i] = i < side;
        }
        final Drainage drainage = new Drainage(side, outlets, new Pause());
        drainage.update(heights);

        final Set<Integer> reached = new TreeSet<>();
        for (int i = 0; i < drainage.getCount(); i++)
        {
            final int cell = drainage.getCell(i);
            if (drainage.isOutlet(cell))
            {
                assertTrue(outlets[cell]);
            }
            else
            {
                assertTrue(reached.contains(drainage.getReceiver(cell)));
                assertTrue(heights[cell] > heights[drainage.getReceiver(cell)]);
            }
            reached.add(cell);
        }
        assertEquals(heights.length, reached.size());
    }
}
