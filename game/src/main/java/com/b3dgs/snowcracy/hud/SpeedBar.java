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
 * The buttons that stop the time and give its speed, each with a sign instead of a text.
 */
final class SpeedBar
{
    /** The color of a sign. */
    private static final int SIGN = 0xFFFFFFFF;
    /** The first column of the first bar of the pause, in shares of the button. */
    private static final float BAR_X = 0.32F;
    /** The space between the starts of the two bars. */
    private static final float BAR_STEP = 0.23F;
    /** The first line of the bars. */
    private static final float BAR_Y = 0.28F;
    /** The width of a bar. */
    private static final float BAR_WIDTH = 0.13F;
    /** The height of a bar. */
    private static final float BAR_HEIGHT = 0.44F;
    /** The space between the starts of two arrows. */
    private static final float ARROW = 0.2F;
    /** The points of an arrow, from the middle of its back: it touches the next one. */
    private static final float[] ARROW_SHAPE =
    {
        0, -0.2F, 0.22F, 0, 0, 0.2F
    };

    /** The points of an arrow, in pixels, set at each drawing. */
    private final float[] arrow = new float[ARROW_SHAPE.length];
    /** The button in use. */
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
     * Get the width of buttons.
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
     * Find the button at a point.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return What it asks, <code>null</code> if there is none.
     */
    Command find(double x, double y)
    {
        final int index = (int) Math.floor((x - left) / (side + space));
        final boolean onLine = y >= top && y < top + side;
        final boolean onButton = index >= 0
                                 && index < Command.SPEEDS.size()
                                 && x - left - index * (side + space) < side;
        return onLine && onButton ? Command.SPEEDS.get(index) : null;
    }

    /**
     * Draw the buttons.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     */
    void draw(CommandBuffer commands, Shapes shapes)
    {
        final float size = (float) side;
        final float y = (float) top;
        for (int i = 0; i < Command.SPEEDS.size(); i++)
        {
            final float x = (float) (left + i * (side + space));
            shapes.color(Hud.PLATE).fillRectangle(commands, x, y, size, size);
            shapes.color(SIGN);
            if (i == 0)
            {
                drawBar(commands, shapes, x + BAR_X * size, y, size);
                drawBar(commands, shapes, x + (BAR_X + BAR_STEP) * size, y, size);
            }
            else
            {
                final float width = ARROW * size;
                for (int j = 0; j < i; j++)
                {
                    drawArrow(commands, shapes, x + (size - i * width) / 2 + j * width, y + size / 2, size);
                }
            }
            if (i == used)
            {
                shapes.color(Button.FRAME).width(Button.FRAME_WIDTH).rectangle(commands, x, y, size, size);
            }
        }
    }

    /**
     * Draw a bar of the pause.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param x Its first column, in pixels.
     * @param y The first line of the button, in pixels.
     * @param size The side of the button, in pixels.
     */
    private static void drawBar(CommandBuffer commands, Shapes shapes, float x, float y, float size)
    {
        shapes.fillRectangle(commands, x, y + BAR_Y * size, BAR_WIDTH * size, BAR_HEIGHT * size);
    }

    /**
     * Draw an arrow.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param x Its first column, in pixels.
     * @param y The line of its middle, in pixels.
     * @param size The side of the button, in pixels.
     */
    private void drawArrow(CommandBuffer commands, Shapes shapes, float x, float y, float size)
    {
        for (int i = 0; i < arrow.length; i += 2)
        {
            arrow[i] = x + ARROW_SHAPE[i] * size;
            arrow[i + 1] = y + ARROW_SHAPE[i + 1] * size;
        }
        shapes.fillPolygon(commands, arrow);
    }
}
