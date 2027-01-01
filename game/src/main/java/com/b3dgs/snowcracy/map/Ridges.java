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

import com.b3dgs.snowcracy.numeric.Pause;

/**
 * Finds the places of the {@link Elevations} beside a near ridge with something farther behind: the wind only blows
 * snow from a ridge there, so the fog does not look for one anywhere else. It follows the function <code>plume</code>
 * of <code>shaders/fog.frag</code>, and never leaves out a place where that one finds some snow.
 */
final class Ridges
{
    /** The color kept of a marked place, half transparent. */
    private static final int MARK = 0x80FFFFFF;
    /** The distance between two ridges looked at, in widths of the picture. */
    private static final double STRIDE = 0.012;
    /** The number of ridges looked at on the left. */
    private static final int COUNT = 8;
    /** How far over the place they are at most, in strides. */
    private static final double OVER = 0.4;
    /** How far under the place they are at most, in strides. */
    private static final double UNDER = 1.6;
    /** The places around that are mixed with one, here and at the ridge. */
    private static final int MIXED = 2;
    /** The largest value of a channel of a color. */
    private static final int CHANNEL = 255;
    /** The place of the depth in a color. */
    private static final int DEPTH = 8;
    /** The depth from which the wind takes no snow. */
    private static final double FAR = 0.42 * CHANNEL;
    /** How much farther than the ridge the place is. */
    private static final double APART = 0.02 * CHANNEL;

    /** The places, row by row. */
    private final int[] places;
    /** The number of columns. */
    private final int width;
    /** The number of lines. */
    private final int height;

    /**
     * Prepare the search.
     * 
     * @param places The height in red, the depth in green and the sky in blue, row by row.
     * @param width The number of columns.
     */
    Ridges(int[] places, int width)
    {
        super();
        this.places = places;
        this.width = width;
        height = places.length / width;
    }

    /**
     * Make the places beside a ridge half transparent, the others stay opaque.
     * 
     * @param pause Gives the turn to the others.
     */
    void mark(Pause pause)
    {
        final double stride = width * STRIDE;
        final int left = (int) Math.ceil(stride * COUNT) + MIXED;
        final int over = (int) Math.ceil(stride * OVER) + MIXED;
        final int[] nearest = measure(pause,
                                      left - (int) Math.floor(stride) + MIXED + 1,
                                      over + (int) Math.ceil(stride * UNDER) + MIXED + 1);
        for (int y = 0; y < height; y++)
        {
            pause.take();
            final int line = Math.max(0, y - over) * width;
            for (int x = 0; x < width; x++)
            {
                final int ridge = nearest[line + Math.max(0, x - left)];
                if (ridge < FAR && getDeepest(x, y) > ridge + APART)
                {
                    places[y * width + x] &= MARK;
                }
            }
        }
    }

    /**
     * Measure the nearest ground around.
     * 
     * @param pause Gives the turn to the others.
     * @param columns The number of columns to look at, from the one of each place to the right.
     * @param lines The number of lines to look at, from the one of each place to the bottom.
     * @return Its depth for each place, over the largest one without ground.
     */
    private int[] measure(Pause pause, int columns, int lines)
    {
        final int[] depths = new int[places.length];
        for (int i = 0; i < depths.length; i++)
        {
            depths[i] = (places[i] & CHANNEL) == 0 ? places[i] >> DEPTH & CHANNEL : CHANNEL + 1;
        }
        for (int y = 0; y < height; y++)
        {
            pause.take();
            spread(depths, y * width, 1, width, columns);
        }
        for (int x = 0; x < width; x++)
        {
            pause.take();
            spread(depths, x, width, height, lines);
        }
        return depths;
    }

    /**
     * Give to each value of a row or of a column the least of those that follow it.
     * 
     * @param values The values.
     * @param first The index of the first one.
     * @param step The difference of index between two.
     * @param count The number of them.
     * @param reach The number of values to look at, with its own.
     */
    private static void spread(int[] values, int first, int step, int count, int reach)
    {
        // Each turn joins two ranges already known.
        int known = 1;
        while (known < reach)
        {
            final int more = Math.min(known, reach - known);
            for (int i = 0; i < count - more; i++)
            {
                final int index = first + i * step;
                values[index] = Math.min(values[index], values[index + more * step]);
            }
            known += more;
        }
    }

    /**
     * Get the farthest of a place and of those mixed with it. The sky is the farthest.
     * 
     * @param column The column of the place.
     * @param line The line of the place.
     * @return Its depth.
     */
    private int getDeepest(int column, int line)
    {
        int depth = 0;
        for (int y = Math.max(0, line - 1); y <= Math.min(height - 1, line + 1); y++)
        {
            for (int x = Math.max(0, column - 1); x <= Math.min(width - 1, column + 1); x++)
            {
                depth = Math.max(depth, places[y * width + x] >> DEPTH & CHANNEL);
            }
        }
        return depth;
    }
}
