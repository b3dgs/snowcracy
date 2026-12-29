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

import com.b3dgs.snowcracy.panorama.Panorama;

/**
 * Follows the way down on the picture, or the way up.
 */
final class Trail
{
    /** The middle of a pixel. */
    private static final double HALF = 0.5;

    /** The ways down. */
    private final FallLines lines;
    /** The pixels of a step, under 0 to go up. */
    private final double step;
    /** The current column. */
    private double x;
    /** The current line. */
    private double y;
    /** The index of the current pixel. */
    private int index;

    /**
     * Create a trail.
     * 
     * @param lines The ways down.
     * @param index The index of the first pixel.
     * @param step The pixels of a step, under 0 to go up.
     */
    Trail(FallLines lines, int index, double step)
    {
        super();
        this.lines = lines;
        this.index = index;
        this.step = step;
        x = index % lines.getPanorama().getWidth() + HALF;
        final int row = index / lines.getPanorama().getWidth();
        y = row + HALF;
    }

    /**
     * Do a step.
     * 
     * @return <code>true</code> if it is still on the ground of the picture, <code>false</code> at its end.
     */
    boolean next()
    {
        final Panorama panorama = lines.getPanorama();
        x += lines.getRight(index) * step;
        y += lines.getDown(index) * step;
        final int column = (int) x;
        final int line = (int) y;
        if (Math.min(x, y) < 0 || column >= panorama.getWidth() || line >= panorama.getHeight())
        {
            return false;
        }
        index = line * panorama.getWidth() + column;
        return panorama.getDepth(index) >= 0;
    }

    /**
     * Get the current pixel.
     * 
     * @return Its index.
     */
    int getIndex()
    {
        return index;
    }

    /**
     * Get the current column.
     * 
     * @return The column, in pixels.
     */
    double getX()
    {
        return x;
    }

    /**
     * Get the current line.
     * 
     * @return The line, in pixels.
     */
    double getY()
    {
        return y;
    }
}
