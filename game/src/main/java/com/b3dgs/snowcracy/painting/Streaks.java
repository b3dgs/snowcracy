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

import com.b3dgs.snowcracy.numeric.Grid;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.numeric.Noise;
import com.b3dgs.snowcracy.panorama.Panorama;

/**
 * Broad streaks along the way down: the snow of the gullies through the rock and the forest.
 */
final class Streaks
{
    // CHECKSTYLE OFF: MagicNumber (the shape of a streak, each read once beside what it does)

    /** The pixels between two places read on a picture of the reference size. */
    private static final double STEP = 4;
    /** Keeps a place read under the last one. */
    private static final double EDGE = 1.001;

    /** The noise of the area. */
    private final Noise noise;
    /** The ways down. */
    private final FallLines lines;
    /** The view. */
    private final Panorama panorama;
    /** The streaks, one for four pixels. */
    private final Grid grid;

    /**
     * Paint the streaks.
     * 
     * @param noise The noise of the area.
     * @param lines The ways down.
     */
    Streaks(Noise noise, FallLines lines)
    {
        super();
        this.noise = noise;
        this.lines = lines;
        panorama = lines.getPanorama();
        grid = new Grid(panorama.getWidth() / 2, panorama.getHeight() / 2);
        for (int i = 0; i < grid.getValues().length; i++)
        {
            lines.getPause().take(i, grid.getWidth());
            final int pixel = 2 * (i / grid.getWidth()) * panorama.getWidth() + 2 * (i % grid.getWidth());
            if (panorama.getDepth(pixel) >= 0)
            {
                grid.getValues()[i] = getStreak(pixel);
            }
        }
    }

    /**
     * Get the streak on a pixel.
     * 
     * @param x The column.
     * @param y The line.
     * @return The streak, about from -1 to 1.
     */
    double get(double x, double y)
    {
        return grid.sample(Math.min(grid.getWidth() - EDGE, x / 2.0), Math.min(grid.getHeight() - EDGE, y / 2.0));
    }

    /**
     * Smear the noise on both sides of a pixel.
     * 
     * @param pixel The index of the pixel.
     * @return The streak.
     */
    private float getStreak(int pixel)
    {
        final boolean far = panorama.getDepth(pixel) > 1;
        final double scale = (far ? 1.9 : 1) / panorama.getSize();
        final int length = far ? 5 : 11;
        final double first = panorama.getMapLeft();
        double sum = 0;
        int count = 0;
        for (int side = -1; side <= 1; side += 2)
        {
            final Trail trail = new Trail(lines, pixel, side * STEP * panorama.getSize());
            boolean more = true;
            for (int i = 0; i < length && more; i++)
            {
                sum += getNoise((first + trail.getX()) * scale, trail.getY() * scale);
                count++;
                more = trail.next();
            }
        }
        return (float) Maths.clamp(sum / count * 2.6, -1.3, 1.3);
    }

    /**
     * Get the noise at a place.
     * 
     * @param x The column on a picture of the reference size.
     * @param y The line on a picture of the reference size.
     * @return The noise.
     */
    private double getNoise(double x, double y)
    {
        return noise.get(x / 8.5 + 60, y / 8.5) + 0.7 * noise.get(x / 19 + 5, y / 19 + 80);
    }
}
