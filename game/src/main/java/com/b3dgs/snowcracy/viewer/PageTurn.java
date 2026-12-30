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
package com.b3dgs.snowcracy.viewer;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.snowcracy.numeric.Maths;

/**
 * The sheet of the map while the player turns it: its blank paper passes over the display, and the other side of the
 * map is behind it.
 */
final class PageTurn
{
    // CHECKSTYLE OFF: MagicNumber (the colors and the shape of the sheet)
    /** The duration of the turn, in seconds. */
    private static final double DURATION = 0.9;
    /** When the sheet covers the whole display, in shares of the turn. */
    private static final double COVERED = 0.5;
    /** The color of the paper. */
    private static final int PAPER = 0xFFF6F1E4;
    /** The color of the paper where it bends. */
    private static final int BEND = 0xFFE2DAC6;
    /** The color of the shadow of the sheet. */
    private static final int SHADOW = 0x38102040;
    /** The width of the bend, in shares of the display. */
    private static final double BEND_WIDTH = 0.035;
    /** How much the edge of the sheet leans, in shares of the display. */
    private static final double LEAN = 0.12;
    /** The number of the last corner of a band. */
    private static final int LAST = 3;

    /** The corners of what is drawn, in pixels. */
    private final float[] corners = new float[2 * (LAST + 1)];
    /** Where the turn is, from 0 to 1. */
    private double place = 1;
    /** Whether the map turns to its other side. */
    private boolean other;

    /**
     * Create the sheet, which is not turning.
     */
    PageTurn()
    {
        super();
    }

    /**
     * Start to turn. A sheet that does not cover the display yet only changes where it goes, another one starts again.
     * 
     * @param away Whether the map turns to its other side, or back to the first one.
     */
    void start(boolean away)
    {
        if (place >= COVERED)
        {
            place = 0;
        }
        other = away;
    }

    /**
     * Stop at once.
     */
    void stop()
    {
        place = 1;
    }

    /**
     * Tell whether the map is turning.
     * 
     * @return <code>true</code> if it is.
     */
    boolean isTurning()
    {
        return place < 1;
    }

    /**
     * Tell which side the map turns to.
     * 
     * @return <code>true</code> for the other side, <code>false</code> for the first one.
     */
    boolean isOther()
    {
        return other;
    }

    /**
     * Turn on.
     * 
     * @param seconds The duration of the step, in seconds.
     * @return <code>true</code> when the sheet covers the display: it is the time to show the other side.
     */
    boolean update(double seconds)
    {
        final double before = place;
        place = Math.min(1, place + seconds / DURATION);
        return before < COVERED && place >= COVERED;
    }

    /**
     * Draw the sheet.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param width The width of the display, in pixels.
     * @param height The height of the display, in pixels.
     */
    void draw(CommandBuffer commands, Shapes shapes, double width, double height)
    {
        if (isTurning())
        {
            // The sheet goes to the side the map turns from: its first edge crosses the display, then its last one.
            final double lean = LEAN * width;
            final double way = width + 2 * lean;
            final double first = way * (1 - Maths.smooth(0, COVERED, place)) - lean;
            final double last = way * (1 - Maths.smooth(COVERED, 1, place)) - lean;
            final double bend = BEND_WIDTH * width;
            band(commands, shapes, SHADOW, first - bend, last + bend, height);
            band(commands, shapes, BEND, first, last, height);
            band(commands, shapes, PAPER, first + bend, last - bend, height);
        }
    }

    /**
     * Draw a band that leans, as high as the display.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param color The color.
     * @param left The column of its left edge in the middle of the display, in pixels.
     * @param right The column of its right edge there, in pixels.
     * @param height The height of the display, in pixels.
     */
    private void band(CommandBuffer commands, Shapes shapes, int color, double left, double right, double height)
    {
        if (right > left)
        {
            final double lean = height * LEAN / 2;
            setCorner(0, left + lean, 0);
            setCorner(1, right + lean, 0);
            setCorner(2, right - lean, height);
            setCorner(LAST, left - lean, height);
            shapes.color(color).fillPolygon(commands, corners);
        }
    }

    /**
     * Place a corner of what is drawn.
     * 
     * @param index The number of the corner.
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     */
    private void setCorner(int index, double x, double y)
    {
        corners[2 * index] = (float) x;
        corners[2 * index + 1] = (float) y;
    }
}
