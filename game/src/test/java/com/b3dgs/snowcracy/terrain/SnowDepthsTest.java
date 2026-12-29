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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Test {@link SnowDepths}.
 */
final class SnowDepthsTest
{
    /** Two altitudes, deeper on the north. */
    private final SnowDepths snow = new SnowDepths(1000, 500, new double[]
    {
        40, 80, 20, 60, 0, 40, 20, 60
    }, new double[]
    {
        0, 1
    });

    /**
     * Create the test.
     */
    SnowDepthsTest()
    {
        super();
    }

    /**
     * Test the depth on the sides, between them and on flat ground.
     */
    @Test
    void testSides()
    {
        assertEquals(40, snow.getDepth(0, 1, 0));
        assertEquals(20, snow.getDepth(0, 0, 1));
        assertEquals(0, snow.getDepth(0, -1, 0));
        assertEquals(20, snow.getDepth(0, 0, -1));
        assertEquals(20, snow.getDepth(0, 0, 0));
        assertEquals(60, snow.getDepth(1, 0, 0));
        assertEquals(1, snow.getTrees(1));
        assertEquals(2, snow.size());
    }

    /**
     * Test the place of an altitude, in the area and out of it.
     */
    @Test
    void testPlace()
    {
        assertEquals(0.5, snow.getPlace(1250));
        assertEquals(0, snow.getPlace(200));
        assertEquals(1, snow.getPlace(4000));
    }

    /**
     * Test which changes are seen: a little snow counts on a thin one, not on a deep one.
     */
    @Test
    void testFar()
    {
        assertFalse(snow.isFar(snow));
        assertTrue(SnowSamples.even(0, 0).isFar(SnowSamples.even(3, 0)));
        assertFalse(SnowSamples.even(150, 0).isFar(SnowSamples.even(160, 0)));
        assertTrue(SnowSamples.even(150, 0).isFar(SnowSamples.even(300, 0)));
        assertTrue(SnowSamples.even(150, 0).isFar(SnowSamples.even(150, 0.2)));
        assertFalse(SnowSamples.even(150, 0).isFar(SnowSamples.even(150, 0.05)));
        assertTrue(snow.isFar(SnowDepths.DEEP) && snow.isFar(SnowSamples.even(20, 0)));
    }

    /**
     * Test that two days with the same snow are equal.
     */
    @Test
    void testEquals()
    {
        assertEquals(SnowSamples.even(20, 0), SnowSamples.even(20, 0));
        assertEquals(SnowSamples.even(20, 0).hashCode(), SnowSamples.even(20, 0).hashCode());
        assertNotEquals(SnowSamples.even(20, 0), SnowSamples.even(21, 0));
        assertNotEquals(SnowSamples.even(20, 0), SnowSamples.even(20, 1));
        assertTrue(snow.toString().contains("80"));
    }

    /**
     * Test that a side without its depths is refused.
     */
    @Test
    void testWrong()
    {
        final double[] few = new double[7];
        final double[] trees = new double[2];
        assertThrows(IllegalArgumentException.class, () -> new SnowDepths(0, 1, few, trees));
        final double[] one = new double[1];
        final double[] four = new double[4];
        assertThrows(IllegalArgumentException.class, () -> new SnowDepths(0, 1, four, one));
    }
}
