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
 * Draws the sign of the currency, a gold snowflake.
 */
final class Flake
{
    /** The color of the currency. */
    private static final int GOLD = 0xFFF5BF2A;
    /** The radius, in letters. */
    private static final double RADIUS = 0.6;
    /** The width of the lines, in letters. */
    private static final double STROKE = 0.1;
    /** The branches. */
    private static final int BRANCHES = 6;
    /** The place of the twigs on a branch, and their length, in shares of it. */
    private static final double TWIG = 0.55;

    /**
     * Draw the sign.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param x The column of its middle, in pixels.
     * @param y The line of its middle, in pixels.
     * @param letter The size of the letters beside it, in pixels.
     */
    static void draw(CommandBuffer commands, Shapes shapes, double x, double y, double letter)
    {
        final double size = RADIUS * letter;
        shapes.color(GOLD).width((float) Math.max(1, STROKE * letter));
        for (int i = 0; i < BRANCHES; i++)
        {
            final double angle = 2 * Math.PI * i / BRANCHES + Math.PI / 2;
            drawTwig(commands, shapes, x, y, angle, size);
            final double column = x + Math.cos(angle) * size * TWIG;
            final double line = y + Math.sin(angle) * size * TWIG;
            drawTwig(commands, shapes, column, line, angle - Math.PI / BRANCHES, size * TWIG);
            drawTwig(commands, shapes, column, line, angle + Math.PI / BRANCHES, size * TWIG);
        }
    }

    /**
     * Draw a line in a direction.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param x The column of its start, in pixels.
     * @param y The line of its start, in pixels.
     * @param angle The direction, in radians.
     * @param length The length, in pixels.
     */
    private static void drawTwig(CommandBuffer commands, Shapes shapes, double x, double y, double angle, double length)
    {
        shapes.line(commands,
                    (float) x,
                    (float) y,
                    (float) (x + Math.cos(angle) * length),
                    (float) (y + Math.sin(angle) * length));
    }

    /**
     * Private constructor.
     */
    private Flake()
    {
        throw new UnsupportedOperationException();
    }
}
