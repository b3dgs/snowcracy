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
package com.b3dgs.snowcracy.construction;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;

/**
 * Draws the bar over what is being built: it fills up until the works are finished.
 */
public final class WorkBar
{
    /** The color around the bar. */
    private static final int EDGE = 0xFF14161E;
    /** The color of the works left. */
    private static final int LEFT = 0xFFFFFFFF;
    /** The color of the works done. */
    private static final int DONE = 0xFFF08C00;
    /** The width of the bar, in units. */
    private static final double WIDTH = 24;
    /** Its height, in units. */
    private static final double HEIGHT = 5;
    /** The size of its edge, in units. */
    private static final double BORDER = 1.2;

    /**
     * Draw a bar.
     * 
     * @param commands The frame.
     * @param shapes The shapes.
     * @param x The column of its middle, in pixels.
     * @param y The line of its middle, in pixels.
     * @param unit The size of a unit, in pixels.
     * @param share The part of the works that is done, from 0 to 1.
     */
    public static void draw(CommandBuffer commands, Shapes shapes, double x, double y, double unit, double share)
    {
        // Whole pixels keep the bar sharp.
        final double border = Math.max(1, Math.rint(BORDER * unit));
        final double width = Math.max(2, Math.rint(WIDTH * unit));
        final double height = Math.max(2, Math.rint(HEIGHT * unit));
        final double left = Math.rint(x - width / 2);
        final double top = Math.rint(y - height / 2);
        fill(commands, shapes.color(EDGE), left - border, top - border, width + 2 * border, height + 2 * border);
        fill(commands, shapes.color(LEFT), left, top, width, height);
        if (share > 0)
        {
            fill(commands, shapes.color(DONE), left, top, Math.max(1, Math.rint(width * share)), height);
        }
    }

    /**
     * Fill a rectangle.
     * 
     * @param commands The frame.
     * @param shapes The shapes, with their color.
     * @param x The left, in pixels.
     * @param y The top, in pixels.
     * @param width The width, in pixels.
     * @param height The height, in pixels.
     */
    private static void fill(CommandBuffer commands, Shapes shapes, double x, double y, double width, double height)
    {
        shapes.fillRectangle(commands, (float) x, (float) y, (float) width, (float) height);
    }

    /**
     * Private constructor.
     */
    private WorkBar()
    {
        throw new UnsupportedOperationException();
    }
}
