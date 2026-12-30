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

/**
 * A part of a picture.
 * 
 * @param left The first column, in pixels.
 * @param top The first line, in pixels.
 * @param right The column after the last one, in pixels.
 * @param bottom The line after the last one, in pixels.
 */
record Area(int left, int top, int right, int bottom)
{
    /** The most that is painted around the foot of an item, with its shadow, in pixels of its drawing. */
    private static final int REACH = 44;
    /** The most that is painted under the foot of an item, in pixels of its drawing. */
    private static final int UNDER = 10;
    /** The pixels added on each side for the smooth edges. */
    private static final int EDGE = 3;

    /**
     * Get the part where an item is painted.
     * 
     * @param item The item.
     * @return The part, a little too large.
     */
    static Area around(TownItem item)
    {
        final double reach = REACH * item.scale() + EDGE;
        return new Area((int) Math.floor(item.x() - reach),
                        (int) Math.floor(item.y() - reach),
                        (int) Math.ceil(item.x() + reach),
                        (int) Math.ceil(item.y() + UNDER * item.scale() + EDGE));
    }

    /**
     * Get the smallest part that holds two of them.
     * 
     * @param other The other part.
     * @return The part.
     */
    Area join(Area other)
    {
        return new Area(Math.min(left, other.left),
                        Math.min(top, other.top),
                        Math.max(right, other.right),
                        Math.max(bottom, other.bottom));
    }

    /**
     * Get what is on a picture.
     * 
     * @param width The width of the picture, in pixels.
     * @param height The height of the picture, in pixels.
     * @return The part, <code>null</code> if nothing is.
     */
    Area cut(int width, int height)
    {
        final Area all = new Area(0, 0, width, height);
        return isOver(all) ? new Area(Math.max(0, left),
                                      Math.max(0, top),
                                      Math.min(width, right),
                                      Math.min(height, bottom))
                           : null;
    }

    /**
     * Tell whether two parts share something.
     * 
     * @param other The other part.
     * @return <code>true</code> if they do.
     */
    boolean isOver(Area other)
    {
        return left < other.right && other.left < right && top < other.bottom && other.top < bottom;
    }

    /**
     * Get the width.
     * 
     * @return The width, in pixels.
     */
    int getWidth()
    {
        return right - left;
    }

    /**
     * Get the height.
     * 
     * @return The height, in pixels.
     */
    int getHeight()
    {
        return bottom - top;
    }

    /**
     * Copy the pixels of the part.
     * 
     * @param pixels The picture, row by row.
     * @param width The width of the picture, in pixels.
     * @return The pixels of the part.
     */
    int[] copy(int[] pixels, int width)
    {
        final int[] kept = new int[getWidth() * getHeight()];
        for (int y = 0; y < getHeight(); y++)
        {
            System.arraycopy(pixels, (top + y) * width + left, kept, y * getWidth(), getWidth());
        }
        return kept;
    }
}
