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

import com.b3dgs.snowcracy.numeric.Pause;

/**
 * A picture that is no part of the ground, at its place over the whole map: the title or the legend.
 */
public final class Plate
{
    /** The first column, in pixels. */
    private final int x;
    /** The first line, in pixels. */
    private final int y;
    /** The width, in pixels. */
    private final int width;
    /** The height, in pixels. */
    private final int height;
    /** The pixels, row by row. */
    private final int[] pixels;

    /**
     * Create the picture of a part of a drawing.
     * 
     * @param sketch The drawing, with something in this part.
     * @param box The part.
     * @param pause The pauses of the painting.
     */
    Plate(Sketch sketch, Box box, Pause pause)
    {
        super();
        x = (int) Math.floor(box.x()) - 1;
        y = (int) Math.floor(box.y()) - 1;
        width = (int) Math.ceil(box.getRight()) + 1 - x;
        height = (int) Math.ceil(box.getBottom()) + 1 - y;
        pixels = sketch.paint(x, y, width, height, pause);
    }

    /**
     * Get its first column.
     * 
     * @return The column on the whole map, in pixels.
     */
    public int getX()
    {
        return x;
    }

    /**
     * Get its first line.
     * 
     * @return The line on the whole map, in pixels.
     */
    public int getY()
    {
        return y;
    }

    /**
     * Get the width.
     * 
     * @return The width, in pixels.
     */
    public int getWidth()
    {
        return width;
    }

    /**
     * Get the height.
     * 
     * @return The height, in pixels.
     */
    public int getHeight()
    {
        return height;
    }

    /**
     * Get the pixels.
     * 
     * @return The pixels, row by row, not to be changed.
     */
    public int[] getPixels()
    {
        return pixels;
    }
}
