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
package com.b3dgs.snowcracy.hud;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;

/**
 * Draws the shapes of a sign, with places and sizes in shares of its size: 0 is its middle, a half is its edge.
 */
final class Sign
{
    /** The color of the signs. */
    static final int WHITE = 0xFFFFFFFF;
    /** The smallest width of a line, in pixels. */
    private static final double MIN_LINE = 1.5;

    /** The frame, <code>null</code> before the first one. */
    private CommandBuffer commands;
    /** Draws the shapes, <code>null</code> before the first frame. */
    private Shapes shapes;
    /** The column of its middle, in pixels. */
    private double middleX;
    /** The line of its middle, in pixels. */
    private double middleY;
    /** Its size, in pixels. */
    private double size;

    /**
     * Create the drawer.
     */
    Sign()
    {
        super();
    }

    /**
     * Take a frame, before its signs.
     * 
     * @param buffer The frame.
     * @param drawer Draws the shapes.
     */
    void open(CommandBuffer buffer, Shapes drawer)
    {
        commands = buffer;
        shapes = drawer;
    }

    /**
     * Start a sign.
     * 
     * @param x The column of its middle, in pixels.
     * @param y The line of its middle, in pixels.
     * @param side Its size, in pixels.
     */
    void start(double x, double y, double side)
    {
        middleX = x;
        middleY = y;
        size = side;
    }

    /**
     * Choose a color.
     * 
     * @param color The color.
     */
    void color(int color)
    {
        shapes.color(color);
    }

    /**
     * Choose the width of the lines.
     * 
     * @param width The width.
     */
    void width(double width)
    {
        shapes.width((float) Math.max(MIN_LINE, width * size));
    }

    /**
     * Fill a circle.
     * 
     * @param x The column of its middle.
     * @param y The line of its middle.
     * @param radius Its radius.
     */
    void circle(double x, double y, double radius)
    {
        shapes.fillCircle(commands, getX(x), getY(y), (float) (radius * size));
    }

    /**
     * Fill a rectangle.
     * 
     * @param x Its first column.
     * @param y Its first line.
     * @param width Its width.
     * @param height Its height.
     */
    void rectangle(double x, double y, double width, double height)
    {
        shapes.fillRectangle(commands, getX(x), getY(y), (float) (width * size), (float) (height * size));
    }

    /**
     * Draw a line.
     * 
     * @param x1 The column of its start.
     * @param y1 The line of its start.
     * @param x2 The column of its end.
     * @param y2 The line of its end.
     */
    void line(double x1, double y1, double x2, double y2)
    {
        shapes.line(commands, getX(x1), getY(y1), getX(x2), getY(y2));
    }

    /**
     * Fill a polygon.
     * 
     * @param shape Its points, a column then a line for each one.
     * @param x What is added to the columns.
     * @param points The points in pixels, as long as the shape: it is overwritten.
     */
    void polygon(double[] shape, double x, float[] points)
    {
        for (int i = 0; i < points.length; i += 2)
        {
            points[i] = getX(shape[i] + x);
            points[i + 1] = getY(shape[i + 1]);
        }
        shapes.fillPolygon(commands, points);
    }

    /**
     * Get a column in pixels.
     * 
     * @param x The column.
     * @return The column, in pixels.
     */
    private float getX(double x)
    {
        return (float) (middleX + x * size);
    }

    /**
     * Get a line in pixels.
     * 
     * @param y The line.
     * @return The line, in pixels.
     */
    private float getY(double y)
    {
        return (float) (middleY + y * size);
    }
}
