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
 * A rectangle of the picture.
 * 
 * @param x The first column, in pixels.
 * @param y The first line, in pixels.
 * @param width The width, in pixels.
 * @param height The height, in pixels.
 */
record Box(double x, double y, double width, double height)
{
    /** The left side of a line. */
    private static final int LEFT = 1;
    /** The right side of a line. */
    private static final int RIGHT = 2;
    /** Over a line. */
    private static final int OVER = 4;
    /** Under a line. */
    private static final int UNDER = 8;

    /**
     * Create a square around a point.
     * 
     * @param x The column of the point, in pixels.
     * @param y The line of the point, in pixels.
     * @param half Half of its side, in pixels.
     * @return The square.
     */
    static Box around(double x, double y, double half)
    {
        return new Box(x - half, y - half, 2 * half, 2 * half);
    }

    /**
     * Create a rectangle around a point.
     * 
     * @param x The column of the point, in pixels.
     * @param y The line of the point, in pixels.
     * @param across Half of its width, in pixels.
     * @param half Half of its height, in pixels.
     * @return The rectangle.
     */
    static Box around(double x, double y, double across, double half)
    {
        return new Box(x - across, y - half, 2 * across, 2 * half);
    }

    /**
     * Get the last column.
     * 
     * @return The column, in pixels.
     */
    double getRight()
    {
        return x + width;
    }

    /**
     * Get the last line.
     * 
     * @return The line, in pixels.
     */
    double getBottom()
    {
        return y + height;
    }

    /**
     * Tell whether it covers a part of another rectangle.
     * 
     * @param other The other rectangle.
     * @return <code>true</code> if it does.
     */
    boolean intersects(Box other)
    {
        return Math.max(x, other.x) < Math.min(getRight(), other.getRight())
               && Math.max(y, other.y) < Math.min(getBottom(), other.getBottom());
    }

    /**
     * Tell whether a line crosses it.
     * 
     * @param x0 The column of the start of the line, in pixels.
     * @param y0 The line of its start, in pixels.
     * @param x1 The column of its end, in pixels.
     * @param y1 The line of its end, in pixels.
     * @return <code>true</code> if it does.
     */
    boolean isCrossed(double x0, double y0, double x1, double y1)
    {
        final int from = getSide(x0, y0);
        final int to = getSide(x1, y1);
        final boolean touched = from == 0 || to == 0;
        return touched || (from & to) == 0 && isAcross(x0, y0, x1, y1);
    }

    /**
     * Tell whether its corners are on both sides of a line without end.
     * 
     * @param x0 The column of a point of the line, in pixels.
     * @param y0 The line of this point, in pixels.
     * @param x1 The column of another point, in pixels.
     * @param y1 The line of this other point, in pixels.
     * @return <code>true</code> if they are.
     */
    private boolean isAcross(double x0, double y0, double x1, double y1)
    {
        // The line passes beside the box when all the corners are on the same side of it.
        final double dx = x1 - x0;
        final double dy = y1 - y0;
        final double first = dx * (y - y0) - dy * (x - x0);
        final double second = dx * (y - y0) - dy * (getRight() - x0);
        final double third = dx * (getBottom() - y0) - dy * (x - x0);
        final double fourth = dx * (getBottom() - y0) - dy * (getRight() - x0);
        return Math.min(Math.min(first, second), Math.min(third, fourth)) <= 0
               && Math.max(Math.max(first, second), Math.max(third, fourth)) >= 0;
    }

    /**
     * Get where a point is around it.
     * 
     * @param px The column of the point, in pixels.
     * @param py The line of the point, in pixels.
     * @return The sides it is on, 0 in the rectangle.
     */
    private int getSide(double px, double py)
    {
        int side = 0;
        if (px < x)
        {
            side = LEFT;
        }
        else if (px > getRight())
        {
            side = RIGHT;
        }
        if (py < y)
        {
            side |= OVER;
        }
        else if (py > getBottom())
        {
            side |= UNDER;
        }
        return side;
    }
}
