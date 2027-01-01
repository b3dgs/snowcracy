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

import java.util.Arrays;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * The snow groomed for the runs, with soft edges, less wide in the distance.
 */
final class Grooming
{
    // CHECKSTYLE OFF: MagicNumber (the shape of a run, each read once beside what it does)

    /** The parts a line is cut in between two points to be seen from close. */
    private static final int BENDS = 4;

    /** The view. */
    private final Panorama panorama;
    /** How far each pixel is from the middle of the nearest run, 1 on its edge. */
    private final float[] away;
    /** How dark the tracks of the machines are, seen from close only. */
    private final double clear;

    /**
     * Groom the runs.
     * 
     * @param panorama The view.
     * @param resort The resort.
     */
    Grooming(Panorama panorama, Resort resort)
    {
        super();
        this.panorama = panorama;
        away = new float[panorama.getWidth() * panorama.getHeight()];
        Arrays.fill(away, 1);
        clear = 0.3 * Maths.clamp(panorama.getZoom() / 2 - 1, 0, 1);
        for (final Run run : resort.runs())
        {
            if (run.grade().isRoute())
            {
                continue;
            }
            final Path path = panorama.getZoom() > 1 ? run.path().bend(BENDS) : run.path();
            for (int i = 1; i < path.size(); i++)
            {
                if (isVisible(path, i - 1) && isVisible(path, i))
                {
                    groom(path, i);
                }
            }
        }
    }

    /**
     * Get how much a pixel is groomed.
     * 
     * @param index The index of the pixel.
     * @return The share, from 0 to 1.
     */
    double get(int index)
    {
        return Maths.smooth(1, 0.55, away[index]);
    }

    /**
     * Get the tracks the machines leave on a pixel, seen from close only.
     * 
     * @param index The index of the pixel.
     * @return How dark they are, from 0 to 1.
     */
    double getMark(int index)
    {
        final double pass = Math.abs((double) away[index] * 5 % 2 - 1);
        return away[index] < 1 ? clear * get(index) * Maths.smooth(0.78, 1, 1 - pass) : 0;
    }

    /**
     * Tell whether a point is seen.
     * 
     * @param path The points.
     * @param index The index of the point.
     * @return <code>true</code> if it is.
     */
    private boolean isVisible(Path path, int index)
    {
        return panorama.isVisible(path.getX(index) / Terrain.SIZE, path.getY(index) / Terrain.SIZE);
    }

    /**
     * Groom the snow between two points.
     * 
     * @param path The points.
     * @param index The index of the second point.
     */
    private void groom(Path path, int index)
    {
        final double u0 = path.getX(index - 1) / Terrain.SIZE;
        final double v0 = path.getY(index - 1) / Terrain.SIZE;
        final double u1 = path.getX(index) / Terrain.SIZE;
        final double v1 = path.getY(index) / Terrain.SIZE;
        final double x0 = panorama.getX(u0, v0);
        final double y0 = panorama.getY(u0, v0);
        final double dx = panorama.getX(u1, v1) - x0;
        final double dy = panorama.getY(u1, v1) - y0;
        final double square = Math.max(Double.MIN_NORMAL, dx * dx + dy * dy);
        final double radius = 7.5 * panorama.getScale(v1) / 240;
        final int right = Math.min(panorama.getWidth() - 1, (int) (Math.max(x0, x0 + dx) + radius + 1));
        final int bottom = Math.min(panorama.getHeight() - 1, (int) (Math.max(y0, y0 + dy) + radius + 1));
        for (int y = Math.max(0, (int) (Math.min(y0, y0 + dy) - radius - 1)); y <= bottom; y++)
        {
            for (int x = Math.max(0, (int) (Math.min(x0, x0 + dx) - radius - 1)); x <= right; x++)
            {
                final double along = Maths.clamp(((x - x0) * dx + (y - y0) * dy) / square, 0, 1);
                final double distance = Maths.length(x - x0 - along * dx, y - y0 - along * dy);
                final int pixel = y * panorama.getWidth() + x;
                away[pixel] = (float) Math.min(away[pixel], distance / radius);
            }
        }
    }
}
