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
package com.b3dgs.snowcracy.painting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.terrain.SnowSamples;

/**
 * Test {@link SnowCover}.
 */
final class SnowCoverTest
{
    /** The accuracy. */
    private static final double ACCURACY = 0.001;

    /** A cover of 4 by 4 pixels. */
    private final SnowCover cover = new SnowCover(16, Exposure.values()[0]);

    /**
     * Create the test.
     */
    SnowCoverTest()
    {
        super();
    }

    /**
     * Test what stands on the ground, under the end of the snow and over it, and a part of the picture.
     */
    @Test
    void testFlat()
    {
        cover.setFlat(5, 1200);
        cover.setFlat(6, 1800);
        final SnowDay day = new SnowDay(SnowSamples.over(1500, 1500, 1500, 1500));
        assertEquals(0, cover.get(5, day), ACCURACY);
        assertEquals(1, cover.get(6, day), ACCURACY);
        assertEquals(1, cover.get(0, day), ACCURACY, "The far ranges never change");
        final SnowCover part = cover.copy(4, new Area(1, 1, 3, 3));
        assertEquals(0, part.get(0, day), ACCURACY);
        assertEquals(1, part.get(1, day), ACCURACY);
    }

    /**
     * Test that the trees follow their own snow, some sooner than others, and that a house hides them.
     */
    @Test
    void testTrees()
    {
        cover.setFlat(5, 1200);
        cover.addTree(5, 1, 0.2);
        cover.setFlat(6, 1200);
        cover.addTree(6, 1, 0.8);
        final SnowDay some = new SnowDay(SnowSamples.even(100, 0.4));
        assertEquals(1, cover.get(5, some), ACCURACY);
        assertEquals(0, cover.get(6, some), ACCURACY);
        assertEquals(1, cover.get(6, new SnowDay(SnowSamples.even(0, 1))), ACCURACY);
        assertEquals(0, cover.copy(4, new Area(1, 1, 3, 3)).get(1, some), ACCURACY);
        cover.setFlat(6, 1200);
        assertEquals(1, cover.get(6, some), ACCURACY);

        cover.setFlat(7, 1200);
        cover.addTree(7, 0.5, 0.8);
        final double half = cover.get(7, some);
        assertTrue(half > 0.4 && half < 0.6, () -> "Half a tree " + half);
    }
}
