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
package com.b3dgs.snowcracy.traffic;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;

/**
 * Draws the sign of the car parks, as on the roads: a white letter on a blue square.
 */
public final class ParkSign
{
    /** The half of the side of the sign with its edge, against the one of the sign. */
    static final double EDGE = 1.18;
    /** The dark of the edge and of the post. */
    private static final int DARK = 0xFF14161E;
    /** The white of the letter. */
    private static final int WHITE = 0xFFFFFFFF;
    /** The left of the letter, in halves of the side. */
    private static final double LEFT = 0.42;
    /** Its top and its bottom. */
    private static final double TALL = 0.66;
    /** The thickness of its lines. */
    private static final double THICK = 0.28;
    /** The middle of its round part from left to right. */
    private static final double ROUND = 0.12;
    /** Its radius. */
    private static final double RADIUS = 0.32;

    /**
     * Draw a sign.
     * 
     * @param commands The frame.
     * @param shapes The shapes.
     * @param x The column of its middle, in pixels.
     * @param y The line of its middle, in pixels.
     * @param half Half of its side, in pixels.
     * @param foot The line under its post, in pixels.
     * @param color The color of its ground.
     */
    public static void draw(CommandBuffer commands,
                            Shapes shapes,
                            double x,
                            double y,
                            double half,
                            double foot,
                            int color)
    {
        final double edge = EDGE * half;
        final double post = Math.max(1, THICK * half / 2);
        if (foot > y)
        {
            fill(commands, shapes.color(DARK), x - post, y, 2 * post, foot - y);
        }
        fill(commands, shapes.color(DARK), x - edge, y - edge, 2 * edge, 2 * edge);
        fill(commands, shapes.color(color), x - half, y - half, 2 * half, 2 * half);
        final double thick = Math.max(2, THICK * half);
        fill(commands, shapes.color(WHITE), x - LEFT * half, y - TALL * half, thick, 2 * TALL * half);
        final double middle = y - (TALL - RADIUS) * half + thick / 2;
        final double outer = RADIUS * half + thick / 2;
        final double inner = Math.max(1, RADIUS * half - thick / 2);
        final double bend = x + ROUND * half;
        final double left = x - LEFT * half;
        fill(commands, shapes, left, middle - outer, bend - left, 2 * outer);
        shapes.fillCircle(commands, (float) bend, (float) middle, (float) outer);
        fill(commands, shapes.color(color), left + thick, middle - inner, bend - left - thick, 2 * inner);
        shapes.fillCircle(commands, (float) bend, (float) middle, (float) inner);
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
    private ParkSign()
    {
        throw new UnsupportedOperationException();
    }
}
