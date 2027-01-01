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
package com.b3dgs.snowcracy.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.numeric.Pause;

/**
 * Test {@link Ridges}.
 */
final class RidgesTest
{
    /** The ridges the shader of the fog looks at. */
    private static final int COUNT = 8;
    /** The steps between the softest and the strongest gust. */
    private static final int GUSTS = 4;

    /** The places. */
    private int[] places;
    /** The number of columns. */
    private int width;

    /**
     * Create the test.
     */
    RidgesTest()
    {
        super();
    }

    /**
     * Read a channel as the shader does, mixed with the places around.
     * 
     * @param x The column, in places.
     * @param y The line, in places.
     * @param shift The place of the channel in a color.
     * @return The value, from 0 to 1.
     */
    private double read(double x, double y, int shift)
    {
        final double left = Math.floor(x - 0.5) + 0.5;
        final double top = Math.floor(y - 0.5) + 0.5;
        final double right = x - left;
        final double down = y - top;
        return (get(left, top, shift) * (1 - right) + get(left + 1, top, shift) * right) * (1 - down)
               + (get(left, top + 1, shift) * (1 - right) + get(left + 1, top + 1, shift) * right) * down;
    }

    /**
     * Get a channel of a place.
     * 
     * @param x The column, brought back on the picture.
     * @param y The line, brought back on the picture.
     * @param shift The place of the channel in a color.
     * @return The value, from 0 to 1.
     */
    private double get(double x, double y, int shift)
    {
        final int column = (int) Maths.clamp(x, 0, width - 1);
        final int line = (int) Maths.clamp(y, 0, places.length / width - 1);
        return (places[line * width + column] >> shift & 0xFF) / 255.0;
    }

    /**
     * Look for a plume as the shader of the fog does, in a wind seen whole at every height.
     * 
     * @param x The column, in places.
     * @param y The line, in places.
     * @param gust The strength of the gust, from 0 to 1.
     * @return <code>true</code> if there is one.
     */
    private boolean hasPlume(double x, double y, double gust)
    {
        final double depth = read(x, y, 8);
        final double sky = Maths.smooth(0.3, 0.7, read(x, y, 0));
        final double stride = width * 0.012;
        boolean found = false;
        for (int i = 1; i <= COUNT && !found; i++)
        {
            final double far = (i - 0.5 + gust) / 8.5;
            final double column = Math.max(0.5, x - stride * i);
            final double line = Math.max(0.5, y + stride * far * (1.6 - 2 * gust));
            final double ridge = read(column, line, 8);
            final double apart = Math.max(sky, Maths.smooth(0.02, 0.06, depth - ridge));
            found = apart > 0 && far < 1 && ridge < 0.42 && read(column, line, 0) < 0.7;
        }
        return found;
    }

    /**
     * Test that each place where the shader finds a plume is marked, and that most of the others are not.
     */
    @Test
    void testPlumes()
    {
        final Elevations ground = TestArea.open(TestArea.create(Start.EMPTY), 1200, 700).createElevations();
        places = ground.getPixels();
        width = ground.getWidth();
        int plumes = 0;
        int marked = 0;
        for (int i = 0; i < places.length; i++)
        {
            boolean plume = false;
            for (int j = 0; j <= GUSTS; j++)
            {
                final double side = (j + 0.5) / (GUSTS + 1);
                plume |= hasPlume(i % width + side, i / width + 1 - side, j / (double) GUSTS);
            }
            final boolean mark = places[i] >>> 24 == 0x80;
            final String place = i % width + " " + i / width;
            assertTrue(mark || !plume, () -> "A plume without a mark at " + place);
            plumes += plume ? 1 : 0;
            marked += mark ? 1 : 0;
        }
        final String counts = plumes + " plumes, " + marked + " marks of " + places.length;
        assertTrue(plumes > 0 && marked < 2 * plumes && marked < places.length / 2, counts);
    }

    /**
     * Test that a mark keeps the color, and that a ground without a ridge has none.
     */
    @Test
    void testColor()
    {
        // The ground on the left and under, near on one side of the sky, then too far for the wind.
        for (final int depth : new int[] {0x10, 0xA0})
        {
            final int ground = 0xFF800000 | depth << 8;
            places = new int[200 * 20];
            width = 200;
            for (int i = 0; i < places.length; i++)
            {
                places[i] = i % width < 100 ? ground : 0xFFFFFFFF;
            }
            new Ridges(places, width).mark(Pause.NONE);
            assertEquals(ground, places[50], "Ground without anything behind");
            assertEquals(depth < 0x80 ? 0x80FFFFFF : 0xFFFFFFFF, places[105], "Sky beside the ground");
            assertEquals(0xFFFFFFFF, places[150], "Sky far from the ground");
        }
    }
}
