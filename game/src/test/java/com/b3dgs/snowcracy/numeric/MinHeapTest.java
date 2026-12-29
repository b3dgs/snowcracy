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

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.RandomSource;

/**
 * Test {@link MinHeap}.
 */
final class MinHeapTest
{
    /**
     * Create the test.
     */
    MinHeapTest()
    {
        super();
    }

    /**
     * Test that the cells come out by their value, whatever their order.
     */
    @Test
    void testOrder()
    {
        final RandomSource random = new RandomSource(4);
        final MinHeap heap = new MinHeap();
        final float[] values = new float[1000];
        for (int i = 0; i < values.length; i++)
        {
            values[i] = (float) random.nextDouble();
            heap.push(values[i], i);
        }
        float last = 0;
        for (int i = 0; i < values.length; i++)
        {
            final float value = values[heap.pop()];
            assertTrue(value >= last);
            last = value;
        }
        assertTrue(heap.isEmpty());
    }
}
