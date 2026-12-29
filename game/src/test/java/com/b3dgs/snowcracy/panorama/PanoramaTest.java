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
import static org.junit.jupiter.api.Assertions.assertSame;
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

    /**
     * Test that a part seen closer shows the same places as the whole picture, and hides the same ones.
     */
    @Test
    void testCut()
    {
        final Panorama part = PANORAMA.cut(4, 1800, 1400, 64, 48);
        assertEquals(64, part.getWidth());
        assertEquals(48, part.getHeight());
        assertEquals(1800, part.getLeft());
        assertEquals(1400, part.getTop());
        assertEquals(3840, part.getFullWidth());
        assertEquals(2400, part.getFullHeight());
        assertEquals(4, part.getZoom());
        assertSame(PANORAMA, part.getWhole());
        assertEquals(4 * PANORAMA.getX(0.3, 0.5) - 1800, part.getX(0.3, 0.5), 1.0E-6);
        assertEquals(4 * PANORAMA.getY(0.3, 0.5) - 1400, part.getY(0.3, 0.5), 12, "The ground is only smoother");
        assertEquals(0.3, part.getU(part.getX(0.3, 0.5), 0.5), 1.0E-6);
        for (int i = 0; i < part.getWidth() * part.getHeight(); i++)
        {
            final int x = (part.getLeft() + i % part.getWidth()) / 4;
            final int y = (part.getTop() + i / part.getWidth()) / 4;
            final double depth = PANORAMA.getDepth(y * PANORAMA.getWidth() + x);
            assertEquals(depth, part.getDepth(i), 0.02);
        }
        for (int i = 0; i < 100; i++)
        {
            assertEquals(PANORAMA.isVisible(i / 100.0, 0.85), part.isVisible(i / 100.0, 0.85));
        }
    }

    /**
     * Test that the rise is the slope of the lowest ground on the picture.
     */
    @Test
    void testRise()
    {
        final double step = 1.0E-4;
        assertTrue(TERRAIN.getHighest() >= TERRAIN.getBase() + TERRAIN.getRise() * 0.9);
        for (int i = 1; i < 9; i++)
        {
            final double v = i / 10.0;
            final double rise = (PANORAMA.getGround(v) - PANORAMA.getGround(v + step)) / step;
            assertEquals(rise, PANORAMA.getRise(v), 1);
        }
        assertEquals(PANORAMA.getRise(0), PANORAMA.getRise(-1));
    }
}
