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
 * The buttons that look closer and from farther, one over the other, each with a sign instead of a text.
 */
final class ZoomBar
{
    // CHECKSTYLE OFF: MagicNumber (the shapes of the signs, in shares of the size of a button)
    /** The color of the sign of a button that does nothing now. */
    private static final int OFF = 0xFF7288B0;
    /** Half of a button. */
    private static final double HALF = 0.5;
    /** The length of the lines of the signs, in shares of a button. */
    private static final double LENGTH = 0.5;
    /** Their thickness. */
    private static final double THICKNESS = 0.12;

    /** Draws the signs. */
    private final Sign sign = new Sign();
    /** The first column, in pixels. */
    private double left;
    /** The first line, in pixels. */
    private double top;
    /** The side of a button, in pixels. */
    private double side = 1;
    /** The space between the buttons, in pixels. */
    private double space;
    /** Whether the map can be looked at closer. */
    private boolean closer = true;
    /** Whether the map can be looked at from farther. */
    private boolean farther;

    /**
     * Create the buttons.
     */
    ZoomBar()
    {
        super();
    }

    /**
     * Give the place.
     * 
     * @param right The column after the last one, in pixels.
     * @param y The first line, in pixels.
     * @param size The side of a button, in pixels.
     * @param gap The space between the buttons, in pixels.
     */
    void setPlace(double right, double y, double size, double gap)
    {
        left = right - size;
        top = y;
        side = size;
        space = gap;
    }

    /**
     * Place the buttons under those of the tools, or beside them where the frame or the day leaves no room.
     * 
     * @param width The width of the frame, in pixels.
     * @param limit The line that they do not pass under the tools, in pixels.
     * @param size The size of the letters, in pixels.
     * @param tools The buttons of the tools.
     * @return The column that the buttons under the panel do not pass, in pixels.
     */
    double place(int width, double limit, int size, ToolStack tools)
    {
        final double gap = Hud.getSpace(size);
        final double button = Hud.ZOOM * size;
        final boolean under = tools.getBottom() + 2 * (button + gap) <= limit;
        final double right = under ? (double) width - size : tools.getLeft() - gap;
        // Beside the tools, they stay under the button that hides the tools.
        setPlace(right, (under ? tools.getBottom() : tools.getFoldBottom()) + gap, button, gap);
        return under ? tools.getLeft() - size : right - button - size;
    }

    /**
     * Get the first column.
     * 
     * @return The column, in pixels.
     */
    double getLeft()
    {
        return left;
    }

    /**
     * Get the line under the buttons.
     * 
     * @return The line, in pixels.
     */
    double getBottom()
    {
        return top + 2 * side + space;
    }

    /**
     * Find the button at a point.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return The command, <code>null</code> if there is none.
     */
    Command find(double x, double y)
    {
        Command found = null;
        if (x >= left && x < left + side)
        {
            if (y >= top && y < top + side)
            {
                found = Command.CLOSER;
            }
            else if (y >= top + side + space && y < top + 2 * side + space)
            {
                found = Command.FARTHER;
            }
        }
        return found;
    }

    /**
     * Tell how the map or the town can be looked at.
     * 
     * @param nearer Whether it can be looked at closer.
     * @param away Whether it can be looked at from farther.
     * @return <code>true</code> if one of them changed.
     */
    boolean setZoom(boolean nearer, boolean away)
    {
        final boolean changed = nearer != closer || away != farther;
        closer = nearer;
        farther = away;
        return changed;
    }

    /**
     * Tell whether a button is there and does nothing now.
     * 
     * @param command Its command.
     * @return <code>true</code> if so.
     */
    boolean isOff(Command command)
    {
        return command == Command.CLOSER && !closer || command == Command.FARTHER && !farther;
    }

    /**
     * Draw the buttons.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param hover The light under the pointer.
     */
    void draw(CommandBuffer commands, Shapes shapes, Hover hover)
    {
        final double x = left + side / 2;
        final double first = top + side / 2;
        final double second = first + side + space;
        sign.open(commands, shapes);
        sign.start(x, first, side);
        sign.color(Hud.PLATE);
        sign.rectangle(-HALF, -HALF, 1, 1);
        sign.color(closer ? Sign.WHITE : OFF);
        sign.rectangle(-LENGTH / 2, -THICKNESS / 2, LENGTH, THICKNESS);
        sign.rectangle(-THICKNESS / 2, -LENGTH / 2, THICKNESS, LENGTH);
        sign.start(x, second, side);
        sign.color(Hud.PLATE);
        sign.rectangle(-HALF, -HALF, 1, 1);
        sign.color(farther ? Sign.WHITE : OFF);
        sign.rectangle(-LENGTH / 2, -THICKNESS / 2, LENGTH, THICKNESS);
        if (closer)
        {
            hover.draw(commands, shapes, left, top, side, side);
        }
        if (farther)
        {
            hover.draw(commands, shapes, left, top + side + space, side, side);
        }
    }
}
