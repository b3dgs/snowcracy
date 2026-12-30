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
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.ResortPlanner;
import com.b3dgs.snowcracy.resort.Station;
import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.terrain.MapSettings;
import com.b3dgs.snowcracy.terrain.SnowDepths;
import com.b3dgs.snowcracy.terrain.SnowSamples;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Test {@link MapPainter}.
 */
final class MapPainterTest
{
    /** The ground of the checks. */
    private static final Terrain TERRAIN = new Terrain(MapSettings.of(38));
    /** The side of a part, in pixels. */
    private static final int PART = 96;
    /** The beds of the town. */
    private static final int BEDS = 4140;
    /** The snow of the parts, in the middle of the mountain. */
    private static final SnowDepths LINES = SnowSamples.over(1600, 1800, 2000, 1900);
    /** The view of the checks. */
    private static final Panorama PANORAMA = new Panorama(TERRAIN, 960, 600);
    /** The resort of the checks. */
    private static final Resort RESORT = new ResortPlanner(TERRAIN, PANORAMA).plan();
    /** The picture of the checks. */
    private static final int[] PIXELS = new MapPainter(TERRAIN, PANORAMA, RESORT).paint().draw(new Look(SnowDepths.DEEP, BEDS));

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
     * Get how light a picture is.
     * 
     * @param pixels The pixels.
     * @return The sum of a channel.
     */
    private static long getLight(int[] pixels)
    {
        return Arrays.stream(pixels).mapToLong(color -> color >> 16 & 0xFF).sum();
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
        again.draw(new Look(SnowSamples.over(1200, 1500, 1900, 1600), BEDS));
        assertArrayEquals(PIXELS, again.draw(new Look(SnowDepths.DEEP, BEDS)));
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
            final long count = countWhite(painting.draw(new Look(SnowSamples.over(line, line, line, line), BEDS)));
            assertTrue(count < previous, count + " white pixels over " + line + " m, " + previous + " before");
            previous = count;
        }
        assertTrue(previous < white / 2, previous + " white pixels without snow, " + white + " with it");
    }

    /**
     * Test that more snow hides more of the ground, from a dusting to a deep one, and that the snow of the trees is
     * another one than the snow of the ground.
     */
    @Test
    void testDepth()
    {
        final Painting painting = new MapPainter(TERRAIN, PANORAMA, RESORT).paint();
        long previous = -1;
        for (final double depth : new double[]
        {
            0, 5, 12, 30, 80, 200
        })
        {
            final long count = countWhite(painting.draw(new Look(SnowSamples.even(depth, 0), BEDS)));
            assertTrue(count > previous, count + " white pixels with " + depth + " cm, " + previous + " with less");
            previous = count;
        }
        final int[] dark = painting.draw(new Look(SnowSamples.even(200, 0), BEDS));
        final int[] some = painting.draw(new Look(SnowSamples.even(200, 0.3), BEDS));
        final int[] white = painting.draw(new Look(SnowSamples.even(200, 1), BEDS));
        assertTrue(getLight(dark) < getLight(some) && getLight(some) < getLight(white));
        assertTrue(getLight(painting.draw(new Look(SnowSamples.even(0, 0), BEDS))) < getLight(painting.draw(new Look(SnowSamples.even(0, 1), BEDS))));
    }

    /**
     * Test that two parts give the same pixels where they meet, whatever the closeness: no line shows between them.
     */
    @Test
    void testParts()
    {
        final MapPainter painter = new MapPainter(TERRAIN, PANORAMA, RESORT);
        final Station town = RESORT.stations().get(0);
        final double x = PANORAMA.getX(town.x() / Terrain.SIZE, town.y() / Terrain.SIZE);
        final double y = PANORAMA.getY(town.x() / Terrain.SIZE, town.y() / Terrain.SIZE);
        for (final double zoom : new double[]
        {
            1.5, 4, 8
        })
        {
            for (final double up : new double[]
            {
                0, 150, 300, 450
            })
            {
                final int left = (int) (x * zoom) - PART;
                final int top = (int) (Math.max(20, y - up) * zoom) - PART;
                final int[] first = painter.paint(zoom, left, top, PART).draw(new Look(LINES, BEDS));
                final int[] second = painter.paint(zoom, left + PART / 2, top + PART / 2, PART).draw(new Look(LINES, BEDS));
                for (int i = 0; i < PART / 2 * (PART / 2); i++)
                {
                    final int column = i % (PART / 2);
                    final int row = i / (PART / 2);
                    assertEquals(Integer.toHexString(first[(row + PART / 2) * PART + column + PART / 2]),
                                 Integer.toHexString(second[row * PART + column]),
                                 () -> "Zoom " + zoom + " up " + up + " at " + column + ", " + row);
                }
            }
        }
    }

    /**
     * Test that the town follows its beds: the houses come one after the other, the mountain does not change, and the
     * same town gives the same picture whatever it was before.
     */
    @Test
    void testTown()
    {
        final Painting painting = new MapPainter(TERRAIN, PANORAMA, RESORT).paint();
        int[] before = painting.draw(new Look(SnowDepths.DEEP, 0));
        for (final int beds : new int[]
        {
            1140, 4140, 8000
        })
        {
            final int[] after = painting.draw(new Look(SnowDepths.DEEP, beds));
            assertTrue(Arrays.mismatch(before, after) > PIXELS.length / 2, "Only the valley changes");
            before = after;
        }
        assertArrayEquals(PIXELS, painting.draw(new Look(SnowDepths.DEEP, BEDS)));
    }

    /**
     * Test that a town painted around its place leaves nothing out: the houses fit in the part they are given.
     */
    @Test
    void testTownArea()
    {
        final TownSketch town = TownSketch.of(TERRAIN, PANORAMA, building -> true, RESORT);
        final int count = PIXELS.length;
        for (final TownItem item : town.items())
        {
            final Canvas canvas = new Canvas(960, new int[count], new SnowCover(count, Exposure.NORTH), 0xFF000000);
            new TownPainter(town, canvas, true).paint(List.of(item));
            final Area area = Area.around(item);
            for (int i = 0; i < count; i++)
            {
                if (canvas.getPixels()[i] != 0)
                {
                    final int x = i % 960;
                    final int y = i / 960;
                    assertTrue(x > area.left() && x < area.right() - 1 && y > area.top() && y < area.bottom() - 1,
                               () -> item + " at " + x + ", " + y);
                }
            }
        }
    }

    /**
     * Test that a part has the colors of the same place of the whole picture, and more details.
     */
    @Test
    void testCloser()
    {
        final int[] part = new MapPainter(TERRAIN, PANORAMA, RESORT).paint(4, 1600, 1000, 256).draw(new Look(SnowDepths.DEEP, BEDS));
        assertTrue(Arrays.stream(part).allMatch(color -> color >>> 24 == 0xFF));
        double whole = 0;
        double closer = 0;
        for (int i = 0; i < 64 * 64; i++)
        {
            whole += (PIXELS[(250 + i / 64) * 960 + 400 + i % 64] >> 16 & 0xFF) / (64.0 * 64);
        }
        for (final int color : part)
        {
            closer += (color >> 16 & 0xFF) / (double) part.length;
        }
        assertEquals(whole, closer, 16);
        assertTrue(Arrays.stream(part).distinct().count() > 1000);
    }
}
