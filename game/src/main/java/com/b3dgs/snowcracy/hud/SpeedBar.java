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
import com.b3dgs.snowcracy.calendar.Pace;
import com.b3dgs.snowcracy.guide.Spot;

/**
 * The buttons that stop the time and give its speed, each with a sign instead of a text.
 */
final class SpeedBar
{
    /** The place of the edges of a button. */
    private static final double HALF = 0.5;
    /** The first columns of the bars of the pause, from the middle of the button and in shares of it. */
    private static final double[] BARS =
    {
        -0.18, 0.05
    };
    /** The first line of the bars. */
    private static final double BAR_Y = -0.22;
    /** The width of a bar. */
    private static final double BAR_WIDTH = 0.13;
    /** The height of a bar. */
    private static final double BAR_HEIGHT = 0.44;
    /** The space between the starts of two arrows. */
    private static final double STEP = 0.2;
    /** The points of an arrow, from the middle of its back: it touches the next one. */
    private static final double[] ARROW =
    {
        0, -0.2, 0.22, 0, 0, 0.2
    };

    /** The points of an arrow, in pixels, set at each drawing. */
    private final float[] points = new float[ARROW.length];
    /** Draws the shapes of the signs. */
    private final Sign sign = new Sign();
    /** The button of the speed in use. */
    private int used;
    /** The first column, in pixels. */
    private double left;
    /** The first line, in pixels. */
    private double top;
    /** The side of a button, in pixels. */
    private double side = 1;
    /** The space between two buttons, in pixels. */
    private double space;

    /**
     * Create the buttons.
     */
    SpeedBar()
    {
        super();
    }

    /**
     * Give the place.
     * 
     * @param x The first column, in pixels.
     * @param y The first line, in pixels.
     * @param size The side of a button, in pixels.
     * @param gap The space between two buttons, in pixels.
     */
    void setPlace(double x, double y, double size, double gap)
    {
        left = x;
        top = y;
        side = size;
        space = gap;
    }

    /**
     * Give the button in use.
     * 
     * @param paused Whether the time is stopped.
     * @param speed The index of the speed.
     */
    void setUsed(boolean paused, int speed)
    {
        used = paused ? 0 : speed + 1;
    }

    /**
     * Get the width of the buttons.
     * 
     * @param size The side of a button, in pixels.
     * @param gap The space between two buttons, in pixels.
     * @return The width, in pixels.
     */
    static double getWidth(double size, double gap)
    {
        return Command.SPEEDS.size() * (size + gap) - gap;
    }

    /**
     * Get the place of the button for what comes in some days: the first speed where they fly by.
     * 
     * @return The place.
     */
    Spot getStart()
    {
        return new Spot(getX(Pace.FLYING + 1), top, side, side);
    }

    /**
     * Find the button at a point.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return What it asks, <code>null</code> if there is none.
     */
    Command find(double x, double y)
    {
        if (y >= top && y < top + side)
        {
            for (int i = 0; i < Command.SPEEDS.size(); i++)
            {
                if (x >= getX(i) && x < getX(i) + side)
                {
                    return Command.SPEEDS.get(i);
                }
            }
        }
        return null;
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
        sign.open(commands, shapes);
        for (int i = 0; i < Command.SPEEDS.size(); i++)
        {
            final double x = getX(i);
            sign.start(x + side / 2, top + side / 2, side);
            sign.color(Hud.PLATE);
            sign.rectangle(-HALF, -HALF, 1, 1);
            drawSpeed(i);
            hover.draw(commands, shapes, x, top, side, side);
            if (i == used)
            {
                shapes.color(Button.FRAME)
                      .width(Button.FRAME_WIDTH)
                      .rectangle(commands, (float) x, (float) top, (float) side, (float) side);
            }
        }
    }

    /**
     * Get the place of a button.
     * 
     * @param index The index of the button.
     * @return Its first column, in pixels.
     */
    private double getX(int index)
    {
        return left + index * (side + space);
    }

    /**
     * Draw the sign of a speed.
     * 
     * @param index The index of the button: the pause, then a speed with as many arrows.
     */
    private void drawSpeed(int index)
    {
        sign.color(Sign.WHITE);
        if (index == 0)
        {
            for (final double x : BARS)
            {
                sign.rectangle(x, BAR_Y, BAR_WIDTH, BAR_HEIGHT);
            }
        }
        for (int i = 0; i < index; i++)
        {
            sign.polygon(ARROW, (i - index * HALF) * STEP, points);
        }
    }
}
