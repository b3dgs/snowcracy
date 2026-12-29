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
package com.b3dgs.snowcracy.panorama;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.terrain.MapSettings;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Test {@link Panorama}.
 */
final class PanoramaTest
{
    /** The ground of the checks. */
    private static final Terrain TERRAIN = new Terrain(MapSettings.of(5));
    /** The view of the checks. */
    private static final Panorama PANORAMA = new Panorama(TERRAIN, 960, 600);

    /**
     * Create the test.
     */
    PanoramaTest()
    {
        super();
    }

    /**
     * Test that a place of the picture gives the place of the ground back.
     */
    @Test
    void testPlaces()
    {
        for (int i = 1; i < 10; i++)
        {
            final double u = i / 10.0;
            assertEquals(u, PANORAMA.getU(PANORAMA.getX(u, 0.4), 0.4), 1.0E-6);
        }
        assertTrue(PANORAMA.getX(0.6, 0.4) > PANORAMA.getX(0.5, 0.4));
        assertTrue(PANORAMA.getScale(0.8) < PANORAMA.getScale(0.1), "The back is smaller than the front");
    }

    /**
     * Test that a place is at the same share of a picture of any size.
     */
    @Test
    void testSizes()
    {
        final Panorama large = new Panorama(TERRAIN, 1920, 1200);
        assertEquals(2.0, large.getSize() / PANORAMA.getSize(), 1.0E-9);
        assertEquals(large.getX(0.3, 0.5), PANORAMA.getX(0.3, 0.5) * 2, 1.0E-6);
        assertEquals(large.getY(0.3, 0.5), PANORAMA.getY(0.3, 0.5) * 2, 1.0E-6);
    }

    /**
     * Test that the sky is over the ground in every column, and that some ground is hidden.
     */
    @Test
    void testDepth()
    {
        int hidden = 0;
        for (int x = 0; x < PANORAMA.getWidth(); x++)
        {
            assertEquals(Panorama.SKY, PANORAMA.getDepth(x));
            assertTrue(PANORAMA.getDepth((PANORAMA.getHeight() - 1) * PANORAMA.getWidth() + x) < 0.1);
            hidden += PANORAMA.isVisible(x / 960.0, 0.85) ? 0 : 1;
        }
        assertTrue(hidden > 0);
        assertTrue(PANORAMA.isVisible(TERRAIN.getVillageU(), TERRAIN.getVillageV()));
    }
}
