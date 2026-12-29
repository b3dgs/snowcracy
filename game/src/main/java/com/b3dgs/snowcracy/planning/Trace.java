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
package com.b3dgs.snowcracy.planning;

import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.GroundPoint;

/**
 * Points with their places on the picture.
 */
final class Trace
{
    /** The points. */
    private final GroundPoint[] points;
    /** Their columns, in pixels. */
    private final double[] xs;
    /** Their lines, in pixels. */
    private final double[] ys;
    /** Whether nothing hides them. */
    private final boolean[] visible;

    /**
     * Create the trace.
     * 
     * @param view The view of the area.
     * @param points The points, one at least.
     */
    Trace(MapView view, GroundPoint... points)
    {
        super();
        this.points = points;
        xs = new double[points.length];
        ys = new double[points.length];
        visible = new boolean[points.length];
        for (int i = 0; i < points.length; i++)
        {
            xs[i] = view.getX(points[i]);
            ys[i] = view.getY(points[i]);
            visible[i] = view.isVisible(points[i]);
        }
    }

    /**
     * Get the nearest point.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return Its index.
     */
    int getNearest(double x, double y)
    {
        int nearest = 0;
        for (int i = 1; i < points.length; i++)
        {
            if (getDistance(i, x, y) < getDistance(nearest, x, y))
            {
                nearest = i;
            }
        }
        return nearest;
    }

    /**
     * Get the distance to a point.
     * 
     * @param index Its index.
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return The distance, in pixels.
     */
    double getDistance(int index, double x, double y)
    {
        return Maths.length(xs[index] - x, ys[index] - y);
    }

    /**
     * Get the distance to the line through the points.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return The distance, in pixels.
     */
    double getLineDistance(double x, double y)
    {
        double best = Double.MAX_VALUE;
        for (int i = 1; i < points.length; i++)
        {
            final double dx = xs[i] - xs[i - 1];
            final double dy = ys[i] - ys[i - 1];
            final double square = Math.max(Double.MIN_NORMAL, dx * dx + dy * dy);
            final double share = Maths.clamp(((x - xs[i - 1]) * dx + (y - ys[i - 1]) * dy) / square, 0, 1);
            best = Math.min(best, Maths.length(xs[i - 1] + share * dx - x, ys[i - 1] + share * dy - y));
        }
        return best;
    }

    /**
     * Get a point.
     * 
     * @param index Its index.
     * @return The point.
     */
    GroundPoint getPoint(int index)
    {
        return points[index];
    }

    /**
     * Tell whether nothing hides a point.
     * 
     * @param index Its index.
     * @return <code>true</code> if it is seen.
     */
    boolean isVisible(int index)
    {
        return visible[index];
    }
}
