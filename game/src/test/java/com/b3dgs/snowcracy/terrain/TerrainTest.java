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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

/**
 * Test {@link Terrain}.
 */
final class TerrainTest
{
    /** The ground of the checks. */
    private static final Terrain TERRAIN = new Terrain(MapSettings.of(5));

    /**
     * Create the test.
     */
    TerrainTest()
    {
        super();
    }

    /**
     * Test that the same settings give the same ground, and another seed another one.
     */
    @Test
    void testSeed()
    {
        final float[] values = TERRAIN.getNear().grid().getValues();

        assertArrayEquals(values, new Terrain(MapSettings.of(5)).getNear().grid().getValues());
        assertFalse(Arrays.equals(values, new Terrain(MapSettings.of(6)).getNear().grid().getValues()));
    }

    /**
     * Test that the ground is over its valley, under the summit asked for and that the town is low.
     */
    @Test
    void testAltitudes()
    {
        final double town = TERRAIN.getAltitude(TERRAIN.getVillageU(), TERRAIN.getVillageV());
        double highest = 0;
        for (int i = 0; i < 100; i++)
        {
            for (int j = 0; j < 100; j++)
            {
                final double altitude = TERRAIN.getAltitude(i / 100.0, j / 100.0);
                assertTrue(altitude > 500, () -> "Altitude " + altitude);
                highest = Math.max(highest, altitude);
            }
        }
        assertTrue(highest <= TERRAIN.getSettings().maxHeight() * 1.05);
        assertTrue(highest >= TERRAIN.getSettings().maxHeight() * 0.85);
        assertTrue(town - TERRAIN.getBase() < TERRAIN.getRise() * 0.15);
    }

    /**
     * Test that the ground faces the side asked for more than the opposite one.
     */
    @Test
    void testExposure()
    {
        int facing = 0;
        int opposite = 0;
        for (int i = 5; i < 95; i++)
        {
            for (int j = 10; j < 70; j++)
            {
                final Exposure exposure = TERRAIN.getExposure(i * 100.0, j * 100.0);
                facing += exposure == Exposure.EAST ? 1 : 0;
                opposite += exposure == Exposure.WEST ? 1 : 0;
                assertTrue(TERRAIN.getSlope(i * 100.0, j * 100.0) >= 0);
            }
        }
        assertTrue(facing > 2 * opposite, facing + " cells to the east, " + opposite + " to the west");
    }
}
