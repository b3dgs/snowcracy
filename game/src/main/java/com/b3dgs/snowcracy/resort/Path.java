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
package com.b3dgs.snowcracy.resort;

import java.util.List;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * A line on the ground: a run, a road or a street.
 */
public final class Path
{
    /** The places of its points from left to right, in meters. */
    private final double[] xs;
    /** The places of its points from front to back, in meters. */
    private final double[] ys;

    /**
     * Create a line.
     * 
     * @param points Its points, one at least, in sides of the area.
     */
    Path(List<Place> points)
    {
        super();
        xs = new double[points.size()];
        ys = new double[points.size()];
        for (int i = 0; i < xs.length; i++)
        {
            xs[i] = points.get(i).u() * Terrain.SIZE;
            ys[i] = points.get(i).v() * Terrain.SIZE;
        }
    }

    /**
     * Create a line.
     * 
     * @param xs The places of its points from left to right, in meters.
     * @param ys The places of its points from front to back, in meters.
     */
    Path(double[] xs, double[] ys)
    {
        super();
        this.xs = xs;
        this.ys = ys;
    }

    /**
     * Get the same line with more points, bent through the first ones instead of turning at them: to be seen closer.
     * 
     * @param steps The parts to cut each part of the line in.
     * @return The line, which keeps each point at its index multiplied by the steps.
     */
    public Path bend(int steps)
    {
        final double[] bentX = new double[(xs.length - 1) * steps + 1];
        final double[] bentY = new double[bentX.length];
        for (int i = 0; i < bentX.length; i++)
        {
            final double share = i % steps / (double) steps;
            bentX[i] = bend(xs, i / steps, share);
            bentY[i] = bend(ys, i / steps, share);
        }
        return new Path(bentX, bentY);
    }

    /**
     * Get a place between two points along the curve through the points around them.
     * 
     * @param values The places of the points.
     * @param from The index of the first point.
     * @param share The share of the way to the next one, from 0 to 1 excluded.
     * @return The place.
     */
    private static double bend(double[] values, int from, double share)
    {
        final int last = values.length - 1;
        return Maths.bend(values[Math.max(0, from - 1)],
                          values[from],
                          values[Math.min(last, from + 1)],
                          values[Math.min(last, from + 2)],
                          share);
    }

    /**
     * Get the number of its points.
     * 
     * @return The count.
     */
    public int size()
    {
        return xs.length;
    }

    /**
     * Get the place of a point from left to right.
     * 
     * @param index The index of the point.
     * @return The place, in meters.
     */
    public double getX(int index)
    {
        return xs[index];
    }

    /**
     * Get the place of a point from front to back.
     * 
     * @param index The index of the point.
     * @return The place, in meters.
     */
    public double getY(int index)
    {
        return ys[index];
    }

    /**
     * Get its length seen from above.
     * 
     * @return The length, in meters.
     */
    public double getLength()
    {
        double length = 0;
        for (int i = 1; i < xs.length; i++)
        {
            length += Maths.length(xs[i] - xs[i - 1], ys[i] - ys[i - 1]);
        }
        return length;
    }

    /**
     * Get a point.
     * 
     * @param index The index of the point.
     * @return The point.
     */
    public GroundPoint getPoint(int index)
    {
        return new GroundPoint(xs[index], ys[index]);
    }

    /**
     * Get the distance along the line from its start to a point.
     * 
     * @param index The index of the point.
     * @return The distance, in meters.
     */
    public double getDistance(int index)
    {
        double length = 0;
        for (int i = 1; i <= index; i++)
        {
            length += Maths.length(xs[i] - xs[i - 1], ys[i] - ys[i - 1]);
        }
        return length;
    }

    /**
     * Get the last point that is not farther along the line than a distance.
     * 
     * @param distance The distance from the start, in meters.
     * @return Its index, the one of an end when the distance is out of the line.
     */
    public int getIndex(double distance)
    {
        double length = 0;
        int index = 0;
        while (index < xs.length - 1 && length <= distance)
        {
            index++;
            length += Maths.length(xs[index] - xs[index - 1], ys[index] - ys[index - 1]);
        }
        return length > distance ? Math.max(0, index - 1) : index;
    }

    /**
     * Get a place beside the line.
     * 
     * @param distance The distance from the start along the line, in meters.
     * @param side The distance to the line, in meters.
     * @return The place.
     */
    public GroundPoint getSide(double distance, double side)
    {
        final int index = Math.min(getIndex(distance), xs.length - 2);
        final double dx = xs[index + 1] - xs[index];
        final double dy = ys[index + 1] - ys[index];
        final double step = Math.max(Double.MIN_NORMAL, Maths.length(dx, dy));
        final double share = Maths.clamp((distance - getDistance(index)) / step, 0, 1);
        return new GroundPoint(xs[index] + share * dx - dy / step * side, ys[index] + share * dy + dx / step * side);
    }

    /**
     * Get the point of the line the nearest to a place.
     * 
     * @param point The place.
     * @return The index of the point.
     */
    public int getNearest(GroundPoint point)
    {
        int nearest = 0;
        double best = Double.MAX_VALUE;
        for (int i = 0; i < xs.length; i++)
        {
            final double distance = Maths.length(xs[i] - point.x(), ys[i] - point.y());
            if (distance < best)
            {
                best = distance;
                nearest = i;
            }
        }
        return nearest;
    }
}
