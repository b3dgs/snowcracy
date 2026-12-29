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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.ResortPlanner;
import com.b3dgs.snowcracy.terrain.MapSettings;
import com.b3dgs.snowcracy.terrain.SnowLines;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Test {@link MapPainter}.
 */
final class MapPainterTest
{
    /** The ground of the checks. */
    private static final Terrain TERRAIN = new Terrain(MapSettings.of(38));
    /** The view of the checks. */
    private static final Panorama PANORAMA = new Panorama(TERRAIN, 960, 600);
    /** The resort of the checks. */
    private static final Resort RESORT = new ResortPlanner(TERRAIN, PANORAMA).plan();
    /** The picture of the checks. */
    private static final int[] PIXELS = new MapPainter(TERRAIN, PANORAMA, RESORT).paint().draw(SnowLines.WHITE);

    /**
     * Count the pixels near white.
     * 
     * @param pixels The picture.
     * @return The count.
     */
    private static long countWhite(int[] pixels)
    {
        return Arrays.stream(pixels).filter(color -> (color & 0xFF) > 230 && (color >> 16 & 0xFF) > 215).count();
    }

    /**
     * Create the test.
     */
    MapPainterTest()
    {
        super();
    }

    /**
     * Test that every pixel is painted, opaque.
     */
    @Test
    void testOpaque()
    {
        assertEquals(960 * 600, PIXELS.length);
        assertTrue(Arrays.stream(PIXELS).allMatch(color -> color >>> 24 == 0xFF));
    }

    /**
     * Test that the same subject gives the same picture.
     */
    @Test
    void testSame()
    {
        final Painting again = new MapPainter(TERRAIN, PANORAMA, RESORT).paint();
        again.draw(new SnowLines(1200, 1500, 1900, 1600));
        assertArrayEquals(PIXELS, again.draw(SnowLines.WHITE));
    }

    /**
     * Test that the sky is blue, that snow covers much of the ground, and that it leaves the low ground first.
     */
    @Test
    void testSnow()
    {
        for (int x = 0; x < 960; x++)
        {
            final int color = PIXELS[x];
            assertTrue((color & 0xFF) > (color >> 16 & 0xFF) + 80, () -> "Sky " + Integer.toHexString(color));
        }
        final long white = countWhite(PIXELS);
        assertTrue(white > PIXELS.length / 4, () -> white + " white pixels");
        final Painting painting = new MapPainter(TERRAIN, PANORAMA, RESORT).paint();
        long previous = white + 1;
        for (final double line : new double[]
        {
            0, 1500, 2000, 2500, 4000
        })
        {
            final long count = countWhite(painting.draw(new SnowLines(line, line, line, line)));
            assertTrue(count < previous, count + " white pixels over " + line + " m, " + previous + " before");
            previous = count;
        }
        assertTrue(previous < white / 2, previous + " white pixels without snow, " + white + " with it");
    }
}
