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

/**
 * A shape: one or several lines of points. The lines of a closed shape are its edges, a line inside another one makes a
 * hole when it turns the other way.
 */
final class Outline
{
    // CHECKSTYLE OFF: MagicNumber (the shape of a circle and of a rounded corner)

    /** The place of the control points of a curve for a quarter of a circle. */
    private static final double ROUND = 0.5523;

    /**
     * Create a closed shape.
     * 
     * @param points The horizontal and vertical places of each point.
     * @return The shape.
     */
    static Outline of(double... points)
    {
        return create(points).build(true);
    }

    /**
     * Create an open line.
     * 
     * @param points The horizontal and vertical places of each point.
     * @return The line.
     */
    static Outline line(double... points)
    {
        return create(points).build(false);
    }

    /**
     * Create a circle around the origin.
     * 
     * @param radius The radius.
     * @return The circle.
     */
    static Outline circle(double radius)
    {
        return ellipse(0, 0, radius, radius);
    }

    /**
     * Create an ellipse.
     * 
     * @param x The horizontal place of its center.
     * @param y The vertical place of its center.
     * @param width Half of its width.
     * @param height Half of its height.
     * @return The ellipse.
     */
    static Outline ellipse(double x, double y, double width, double height)
    {
        final double cx = width * ROUND;
        final double cy = height * ROUND;
        return new OutlineBuilder().move(x + width, y)
                                   .curve(x + width, y + cy, x + cx, y + height, x, y + height)
                                   .curve(x - cx, y + height, x - width, y + cy, x - width, y)
                                   .curve(x - width, y - cy, x - cx, y - height, x, y - height)
                                   .curve(x + cx, y - height, x + width, y - cy, x + width, y)
                                   .build(true);
    }

    /**
     * Create a rectangle.
     * 
     * @param left The left edge.
     * @param top The top edge.
     * @param right The right edge.
     * @param bottom The bottom edge.
     * @return The rectangle.
     */
    static Outline box(double left, double top, double right, double bottom)
    {
        return of(left, top, right, top, right, bottom, left, bottom);
    }

    /**
     * Create a rectangle with round corners.
     * 
     * @param box The rectangle.
     * @param radius The radius of the corners.
     * @return The rectangle.
     */
    static Outline roundBox(Box box, double radius)
    {
        final double left = box.x();
        final double top = box.y();
        final double right = box.getRight();
        final double bottom = box.getBottom();
        final double c = radius * (1 - ROUND);
        return new OutlineBuilder().move(left + radius, top)
                                   .line(right - radius, top)
                                   .curve(right - c, top, right, top + c, right, top + radius)
                                   .line(right, bottom - radius)
                                   .curve(right, bottom - c, right - c, bottom, right - radius, bottom)
                                   .line(left + radius, bottom)
                                   .curve(left + c, bottom, left, bottom - c, left, bottom - radius)
                                   .line(left, top + radius)
                                   .curve(left, top + c, left + c, top, left + radius, top)
                                   .build(true);
    }

    /**
     * Start a shape from points.
     * 
     * @param points The horizontal and vertical places of each point.
     * @return The builder.
     */
    private static OutlineBuilder create(double... points)
    {
        final OutlineBuilder builder = new OutlineBuilder().move(points[0], points[1]);
        for (int i = 2; i < points.length; i += 2)
        {
            builder.line(points[i], points[i + 1]);
        }
        return builder;
    }

    /** The horizontal and vertical places of each point. */
    private final float[] points;
    /** The number of points up to the end of each line. */
    private final int[] ends;
    /** <code>true</code> if the last point of each line is linked with the first one. */
    private final boolean closed;

    /**
     * Create a shape.
     * 
     * @param points The horizontal and vertical places of each point.
     * @param ends The number of points up to the end of each line.
     * @param closed <code>true</code> if the last point of each line is linked with the first one.
     */
    Outline(float[] points, int[] ends, boolean closed)
    {
        super();
        this.points = points;
        this.ends = ends;
        this.closed = closed;
    }

    /**
     * Get the number of points.
     * 
     * @return The count.
     */
    int size()
    {
        return points.length / 2;
    }

    /**
     * Get the horizontal place of a point.
     * 
     * @param index The index of the point.
     * @return The place.
     */
    float getX(int index)
    {
        return points[2 * index];
    }

    /**
     * Get the vertical place of a point.
     * 
     * @param index The index of the point.
     * @return The place.
     */
    float getY(int index)
    {
        return points[2 * index + 1];
    }

    /**
     * Get the number of lines.
     * 
     * @return The count.
     */
    int getLines()
    {
        return ends.length;
    }

    /**
     * Get the first point of a line.
     * 
     * @param line The index of the line.
     * @return The index of the point.
     */
    int getStart(int line)
    {
        return line == 0 ? 0 : ends[line - 1];
    }

    /**
     * Get the end of a line.
     * 
     * @param line The index of the line.
     * @return The index after its last point.
     */
    int getEnd(int line)
    {
        return ends[line];
    }

    /**
     * Tell whether it is closed.
     * 
     * @return <code>true</code> if the last point of each line is linked with the first one.
     */
    boolean isClosed()
    {
        return closed;
    }
}
