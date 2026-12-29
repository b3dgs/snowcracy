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

import java.util.Arrays;

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * Builds a shape, point by point.
 */
final class OutlineBuilder
{
    /** The parts of a curve. */
    private static final int PARTS = 6;
    /** The first count of numbers. */
    private static final int CAPACITY = 64;

    /** The horizontal and vertical places of each point. */
    private float[] points = new float[CAPACITY];
    /** The number of points. */
    private int count;
    /** The number of points up to the end of each line. */
    private int[] ends = new int[0];

    /**
     * Create a builder.
     */
    OutlineBuilder()
    {
        super();
    }

    /**
     * Start a new line.
     * 
     * @param x The horizontal place of its first point.
     * @param y The vertical place of its first point.
     * @return The builder itself.
     */
    OutlineBuilder move(double x, double y)
    {
        finish();
        return line(x, y);
    }

    /**
     * Go straight to a point.
     * 
     * @param x The horizontal place of the point.
     * @param y The vertical place of the point.
     * @return The builder itself.
     */
    OutlineBuilder line(double x, double y)
    {
        final int index = 2 * count;
        if (index + 2 > points.length)
        {
            points = Arrays.copyOf(points, index + CAPACITY + count);
        }
        points[index] = (float) x;
        points[index + 1] = (float) y;
        count++;
        return this;
    }

    /**
     * Go to a point by a curve.
     * 
     * @param x1 The horizontal place of the first control point.
     * @param y1 The vertical place of the first control point.
     * @param x2 The horizontal place of the second control point.
     * @param y2 The vertical place of the second control point.
     * @param x The horizontal place of the point.
     * @param y The vertical place of the point.
     * @return The builder itself.
     */
    OutlineBuilder curve(double x1, double y1, double x2, double y2, double x, double y)
    {
        final double x0 = points[2 * count - 2];
        final double y0 = points[2 * count - 1];
        for (int i = 1; i <= PARTS; i++)
        {
            final double share = i / (double) PARTS;
            line(getCurve(x0, x1, x2, x, share), getCurve(y0, y1, y2, y, share));
        }
        return this;
    }

    /**
     * Build the shape.
     * 
     * @param closed <code>true</code> to link the last point of each line with the first one.
     * @return The shape.
     */
    Outline build(boolean closed)
    {
        finish();
        return new Outline(Arrays.copyOf(points, 2 * count), ends.clone(), closed);
    }

    /**
     * End the current line.
     */
    private void finish()
    {
        final int last = ends.length == 0 ? 0 : ends[ends.length - 1];
        if (count > last)
        {
            ends = Arrays.copyOf(ends, ends.length + 1);
            ends[ends.length - 1] = count;
        }
    }

    /**
     * Get a point of a curve.
     * 
     * @param from The place of its start.
     * @param first The place of its first control point.
     * @param second The place of its second control point.
     * @param to The place of its end.
     * @param share The share of the way, from 0 to 1.
     * @return The place.
     */
    private static double getCurve(double from, double first, double second, double to, double share)
    {
        final double middle = Maths.mix(first, second, share);
        return Maths.mix(Maths.mix(Maths.mix(from, first, share), middle, share),
                         Maths.mix(middle, Maths.mix(second, to, share), share),
                         share);
    }
}
