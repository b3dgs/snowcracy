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

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * The way down at each pixel of the picture: a painter follows it with the brush.
 */
final class FallLines
{
    /** The kilometers of a side of the area. */
    private static final double KILOMETERS = Terrain.SIZE / 1000;
    /** The depth used to measure how the ground goes up on the picture. */
    private static final double DEPTH = 0.002;

    /** The view. */
    private final Panorama panorama;
    /** Cuts the computation into slices. */
    private final Pause pause;
    /** The columns to the next pixel of the way down. */
    private final float[] right;
    /** The lines to the next pixel of the way down. */
    private final float[] down;

    /**
     * Find the ways down.
     * 
     * @param panorama The view.
     * @param near The relief of the ski area.
     * @param far The relief of the far ranges.
     * @param pause Cuts the computation into slices.
     */
    FallLines(Panorama panorama, Relief near, Relief far, Pause pause)
    {
        super();
        this.panorama = panorama;
        this.pause = pause;
        right = new float[panorama.getWidth() * panorama.getHeight()];
        down = new float[right.length];
        for (int i = 0; i < right.length; i++)
        {
            pause.take(i, panorama.getWidth());
            final double v = panorama.getDepth(i);
            if (v >= 0)
            {
                find(i, v, v <= 1 ? near : far);
            }
        }
    }

    /**
     * Get the pauses of the computation.
     * 
     * @return The pauses.
     */
    Pause getPause()
    {
        return pause;
    }

    /**
     * Get the view.
     * 
     * @return The panorama.
     */
    Panorama getPanorama()
    {
        return panorama;
    }

    /**
     * Get the columns to the next pixel of the way down.
     * 
     * @param index The index of the pixel.
     * @return The columns, for a step of one pixel.
     */
    float getRight(int index)
    {
        return right[index];
    }

    /**
     * Get the lines to the next pixel of the way down.
     * 
     * @param index The index of the pixel.
     * @return The lines, for a step of one pixel.
     */
    float getDown(int index)
    {
        return down[index];
    }

    /**
     * Find the way down at a pixel.
     * 
     * @param index The index of the pixel.
     * @param v The place it shows from front to back.
     * @param relief The relief there.
     */
    private void find(int index, double v, Relief relief)
    {
        final double u = panorama.getU(index % panorama.getWidth() + 1 / 2.0, v);
        final double column = relief.heights().getColumn(u);
        final double row = relief.heights().getRow(v);
        final double slopeX = relief.slopeX().sample(column, row);
        final double slopeY = relief.slopeY().sample(column, row);
        final double rise = (panorama.getGround(v) - panorama.getGround(v + DEPTH)) / DEPTH / KILOMETERS;
        final double x = -slopeX * panorama.getScale(v);
        final double y = slopeY * rise + (slopeX * slopeX + slopeY * slopeY) * panorama.getLift(v);
        final double length = Maths.length(x, y);
        final boolean flat = length < Float.MIN_NORMAL;
        right[index] = flat ? 0 : (float) (x / length);
        down[index] = flat ? 1 : (float) (y / length);
    }
}
