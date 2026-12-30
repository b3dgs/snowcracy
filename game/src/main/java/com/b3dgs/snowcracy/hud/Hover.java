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

import java.util.Objects;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;

/**
 * The light on the button under the pointer. It comes in a moment, and is on one button at most. Each button draws it
 * over its plate.
 */
final class Hover
{
    /** How long the light takes to come, in seconds. */
    static final double DURATION = 0.1;
    /** The color of the light and of its edge. */
    private static final int LIGHT = 0x00FFFFFF;
    /** The opacity of the light, from 0 to 255. */
    private static final double PLATE = 56;
    /** The opacity of its edge, from 0 to 255. */
    private static final double EDGE = 190;
    /** The width of its edge, in pixels. */
    private static final float EDGE_WIDTH = 2;
    /** The place of the opacity in a color. */
    private static final int ALPHA = 24;

    /** The button under the pointer, <code>null</code> for none. */
    private Object button;
    /** The column of the pointer, in pixels. */
    private double x;
    /** The line of the pointer, in pixels. */
    private double y;
    /** How much of the light is there, from 0 to 1. */
    private double strength;

    /**
     * Create without light.
     */
    Hover()
    {
        super();
    }

    /**
     * Follow the pointer.
     * 
     * @param pointed What tells the button under it from the others, as its command, <code>null</code> for none.
     * @param column Its column, in pixels.
     * @param line Its line, in pixels.
     * @param seconds The time since the last call, in seconds.
     */
    void update(Object pointed, double column, double line, double seconds)
    {
        strength = Objects.equals(pointed, button) ? Math.min(1, strength + seconds / DURATION) : 0;
        button = pointed;
        x = column;
        y = line;
    }

    /**
     * Light nothing.
     */
    void clear()
    {
        button = null;
        strength = 0;
    }

    /**
     * Get how much of the light is on a button.
     * 
     * @param left Its first column, in pixels.
     * @param top Its first line, in pixels.
     * @param width Its width, in pixels.
     * @param height Its height, in pixels.
     * @return The light, from 0 to 1.
     */
    double getStrength(double left, double top, double width, double height)
    {
        final boolean within = x >= left && x < left + width && y >= top && y < top + height;
        return button != null && within ? strength : 0;
    }

    /**
     * Draw the light on a button if the pointer is over it.
     * 
     * @param commands The frame.
     * @param shapes Draws the light.
     * @param left Its first column, in pixels.
     * @param top Its first line, in pixels.
     * @param width Its width, in pixels.
     * @param height Its height, in pixels.
     */
    void draw(CommandBuffer commands, Shapes shapes, double left, double top, double width, double height)
    {
        draw(commands, shapes, getStrength(left, top, width, height), left, top, width, height);
    }

    /**
     * Draw the light on a button whose place under the pointer is larger than what is seen of it.
     * 
     * @param commands The frame.
     * @param shapes Draws the light.
     * @param light The light, from 0 to 1.
     * @param left The first column seen, in pixels.
     * @param top The first line seen, in pixels.
     * @param width The width seen, in pixels.
     * @param height The height seen, in pixels.
     */
    static void draw(CommandBuffer commands,
                     Shapes shapes,
                     double light,
                     double left,
                     double top,
                     double width,
                     double height)
    {
        if (light > 0)
        {
            shapes.color(getColor(PLATE * light))
                  .fillRectangle(commands, (float) left, (float) top, (float) width, (float) height);
            shapes.color(getColor(EDGE * light))
                  .width(EDGE_WIDTH)
                  .rectangle(commands, (float) left, (float) top, (float) width, (float) height);
        }
    }

    /**
     * Get the light with an opacity.
     * 
     * @param opacity The opacity, from 0 to 255.
     * @return The color.
     */
    private static int getColor(double opacity)
    {
        return (int) opacity << ALPHA | LIGHT;
    }
}
