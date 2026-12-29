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

import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.terrain.SnowLines;

/**
 * The painted mountain, under the snow and bare: it gives the picture of any day without painting it again.
 */
public final class Painting
{
    /** The width, in pixels. */
    private final int width;
    /** The pixels with snow everywhere, row by row. */
    private final int[] snowy;
    /** The pixels without snow. */
    private final int[] bare;
    /** Tells how much snow each pixel shows. */
    private final SnowCover cover;
    /** The pauses of what draws the picture. */
    private final Pause pause;

    /**
     * Create the painting. The arrays are kept.
     * 
     * @param width The width, in pixels.
     * @param snowy The pixels with snow everywhere, row by row.
     * @param bare The pixels without snow.
     * @param cover Tells how much snow each pixel shows.
     * @param pause The pauses of what draws the picture.
     */
    Painting(int width, int[] snowy, int[] bare, SnowCover cover, Pause pause)
    {
        super();
        this.width = width;
        this.snowy = snowy;
        this.bare = bare;
        this.cover = cover;
        this.pause = pause;
    }

    /**
     * Create a painting of one picture, which no snow changes.
     * 
     * @param width The width, in pixels.
     * @param pixels The pixels, row by row.
     * @return The painting.
     */
    public static Painting of(int width, int[] pixels)
    {
        final int[] copy = pixels.clone();
        return new Painting(width, copy, copy, new SnowCover(copy.length, Exposure.NORTH), Pause.NONE);
    }

    /**
     * Cut the middle of a square painting.
     * 
     * @param margin The pixels to leave on each side.
     * @param side The width and the height to keep, in pixels.
     * @return The part kept.
     */
    Painting crop(int margin, int side)
    {
        return new Painting(side,
                            crop(snowy, width, margin, side),
                            crop(bare, width, margin, side),
                            cover.crop(width, margin, side),
                            pause);
    }

    /**
     * Cut the middle of a square of pixels.
     * 
     * @param pixels The pixels.
     * @param width The width of the square.
     * @param margin The pixels to leave on each side.
     * @param side The width and the height to keep.
     * @return The pixels kept.
     */
    private static int[] crop(int[] pixels, int width, int margin, int side)
    {
        final int[] kept = new int[side * side];
        for (int y = 0; y < side; y++)
        {
            System.arraycopy(pixels, (y + margin) * width + margin, kept, y * side, side);
        }
        return kept;
    }

    /**
     * Get the picture of a day.
     * 
     * @param snow Where the ground is white.
     * @return The pixels, row by row, opaque.
     */
    public int[] draw(SnowLines snow)
    {
        final float[] ends = SnowCover.getEnds(snow);
        final int[] pixels = new int[snowy.length];
        for (int i = 0; i < pixels.length; i++)
        {
            pause.take(i, width);
            final double share = cover.get(i, ends);
            if (share >= 1)
            {
                pixels[i] = snowy[i];
            }
            else
            {
                pixels[i] = share <= 0 ? bare[i] : Tone.mix(bare[i], snowy[i], share);
            }
        }
        return pixels;
    }
}
