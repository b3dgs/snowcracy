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
package com.b3dgs.snowcracy.overlay;

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * A line on the picture: a run or a lift.
 */
final class Route
{
    /** The pixels over which a direction is measured, so that the letters are steady. */
    private static final double STEADY = 7;

    /** The column of each point, in pixels. */
    private final double[] xs;
    /** The line of each point, in pixels. */
    private final double[] ys;
    /** Whether each point is seen. */
    private final boolean[] visible;
    /** The distance of each point from the first one, in pixels. */
    private final double[] distances;

    /**
     * Create a line.
     * 
     * @param xs The column of each point, in pixels.
     * @param ys The line of each point, in pixels.
     * @param visible Whether each point is seen.
     */
    Route(double[] xs, double[] ys, boolean[] visible)
    {
        super();
        this.xs = xs;
        this.ys = ys;
        this.visible = visible;
        distances = new double[xs.length];
        for (int i = 1; i < xs.length; i++)
        {
            distances[i] = distances[i - 1] + Maths.length(xs[i] - xs[i - 1], ys[i] - ys[i - 1]);
        }
    }

    /**
     * Get the number of points.
     * 
     * @return The count.
     */
    int size()
    {
        return xs.length;
    }

    /**
     * Get the column of a point.
     * 
     * @param index The index of the point.
     * @return The column, in pixels.
     */
    double getX(int index)
    {
        return xs[index];
    }

    /**
     * Get the line of a point.
     * 
     * @param index The index of the point.
     * @return The line, in pixels.
     */
    double getY(int index)
    {
        return ys[index];
    }

    /**
     * Tell whether the way to a point is seen, at one of its ends at least.
     * 
     * @param index The index of the point, from 1.
     * @return <code>true</code> if it is.
     */
    boolean isVisible(int index)
    {
        return visible[index - 1] || visible[index];
    }

    /**
     * Get the length.
     * 
     * @return The length, in pixels.
     */
    double getLength()
    {
        return distances[distances.length - 1];
    }

    /**
     * Get the same line from its end.
     * 
     * @return The line.
     */
    Route reverse()
    {
        final int count = xs.length;
        final double[] otherX = new double[count];
        final double[] otherY = new double[count];
        final boolean[] otherVisible = new boolean[count];
        for (int i = 0; i < count; i++)
        {
            otherX[i] = xs[count - 1 - i];
            otherY[i] = ys[count - 1 - i];
            otherVisible[i] = visible[count - 1 - i];
        }
        return new Route(otherX, otherY, otherVisible);
    }

    /**
     * Get a place on the line.
     * 
     * @param distance The distance from its start, in pixels.
     * @return The place.
     */
    Mark getMark(double distance)
    {
        int end = 1;
        while (end < distances.length - 1 && distances[end] < distance)
        {
            end++;
        }
        final int start = end - 1;
        final double share = Maths.clamp((distance - distances[start])
                                         / Math.max(Float.MIN_NORMAL, distances[end] - distances[start]),
                                         0,
                                         1);
        int before = start;
        while (before > 0 && distances[end] - distances[before] < STEADY)
        {
            before--;
        }
        int after = end;
        while (after < distances.length - 1 && distances[after] - distances[start] < STEADY)
        {
            after++;
        }
        return new Mark(Maths.mix(xs[start], xs[end], share),
                        Maths.mix(ys[start], ys[end], share),
                        Maths.angle(ys[after] - ys[before], xs[after] - xs[before]),
                        visible[end]);
    }

    /**
     * Get the whole line.
     * 
     * @return The shape, open.
     */
    Outline getLine()
    {
        return getPart(0, xs.length - 1);
    }

    /**
     * Get a part of the line.
     * 
     * @param from The index of its first point.
     * @param to The index of its last point.
     * @return The shape, open.
     */
    Outline getPart(int from, int to)
    {
        final OutlineBuilder builder = new OutlineBuilder();
        for (int i = from; i <= to; i++)
        {
            builder.line(xs[i], ys[i]);
        }
        return builder.build(false);
    }

    /**
     * Get dashes along a part of the line.
     * 
     * @param from The index of its first point.
     * @param to The index of its last point.
     * @param dash The length of a dash, in pixels.
     * @param gap The length between two dashes, in pixels.
     * @return The shape, open.
     */
    Outline getDashes(int from, int to, double dash, double gap)
    {
        final OutlineBuilder builder = new OutlineBuilder();
        double start = distances[from];
        while (start < distances[to])
        {
            final double end = Math.min(distances[to], start + dash);
            final Mark first = getMark(start);
            final Mark middle = getMark((start + end) / 2);
            final Mark last = getMark(end);
            builder.move(first.x, first.y).line(middle.x, middle.y).line(last.x, last.y);
            start += dash + gap;
        }
        return builder.build(false);
    }

    /**
     * A place on a line.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @param angle The direction there, in radians, clockwise on the picture.
     * @param visible <code>true</code> if it is seen.
     */
    record Mark(double x, double y, double angle, boolean visible)
    {
        // Values only.
    }
}
