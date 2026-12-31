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
package com.b3dgs.snowcracy.planning;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;

/**
 * The sign of a snowpark on the map: a jump and the rider over it, on the color of the parks.
 */
public final class ParkMark
{
    /** The color of the parks, which no level of run has. */
    public static final int COLOR = 0xFF7A3CC8;
    /** The ground of the sign and what is on it. */
    private static final int WHITE = 0xFFFFFFFF;
    /** The size of the edge, for a radius of 1. */
    private static final double EDGE = 1.18;
    /** The corners of the jump, for a radius of 1. */
    private static final double[] JUMP =
    {
        -0.72, 0.42, -0.1, 0.22, 0.28, -0.14, 0.28, 0.42
    };
    /** The size of the rider, for a radius of 1. */
    private static final double RIDER = 0.17;
    /** The column of the rider, for a radius of 1. */
    private static final double RIDER_X = 0.44;
    /** The line of the rider, for a radius of 1. */
    private static final double RIDER_Y = -0.44;

    /** The corners of the jump as it is drawn. */
    private final float[] corners = new float[JUMP.length];

    /**
     * Create the sign.
     */
    public ParkMark()
    {
        super();
    }

    /**
     * Draw the sign.
     * 
     * @param commands The frame.
     * @param shapes Draws it.
     * @param x The column of its middle, in pixels.
     * @param y Its line, in pixels.
     * @param radius Its radius, in pixels.
     */
    public void draw(CommandBuffer commands, Shapes shapes, double x, double y, double radius)
    {
        shapes.color(WHITE).fillCircle(commands, (float) x, (float) y, (float) (EDGE * radius));
        shapes.color(COLOR).fillCircle(commands, (float) x, (float) y, (float) radius);
        for (int i = 0; i < corners.length; i++)
        {
            corners[i] = (float) ((i % 2 == 0 ? x : y) + JUMP[i] * radius);
        }
        shapes.color(WHITE).fillPolygon(commands, corners);
        shapes.fillCircle(commands,
                          (float) (x + RIDER_X * radius),
                          (float) (y + RIDER_Y * radius),
                          (float) (RIDER * radius));
    }
}
