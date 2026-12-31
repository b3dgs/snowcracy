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
package com.b3dgs.snowcracy.guide;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.snowcracy.numeric.Maths;

/**
 * The pencil of the guide: it circles by hand what to press, in a color no run and no lift has.
 */
public final class Pencil
{
    /** The color of its line. */
    public static final int COLOR = 0xFF6A2FA0;
    /** The color behind its line, to be seen on the forest too. */
    static final int HALO = 0xFFFFFFFF;
    /** The width of the halo, in widths of the line. */
    static final double HALO_WIDTH = 2;
    /** The number of parts of a circle. */
    private static final int PARTS = 44;
    /** The turns of a circle: its ends cross, as those drawn by hand. */
    private static final double TURNS = 1.1;
    /** Where it starts, in turns. */
    private static final double START = -0.3;
    /** How much wider it ends than it starts. */
    private static final double WIDER = 0.14;
    /** The columns of a circle, from -1 to 1 about. */
    private static final double[] XS = createRound(false);
    /** The lines of a circle, from -1 to 1 about. */
    private static final double[] YS = createRound(true);

    /**
     * Create the places of a circle.
     * 
     * @param line Whether to get the lines rather than the columns.
     * @return The places, from the start to the end.
     */
    private static double[] createRound(boolean line)
    {
        final double[] places = new double[PARTS + 1];
        for (int i = 0; i <= PARTS; i++)
        {
            final double share = (double) i / PARTS;
            final double angle = 2 * Math.PI * (START + TURNS * share);
            places[i] = (line ? Maths.sin(angle) : Maths.cos(angle)) * (1 + WIDER * (share - 1.0 / 2));
        }
        return places;
    }

    /**
     * Square the place of a circle a little, so that it goes around a button.
     * 
     * @param value The place, from -1 to 1 about.
     * @return The place.
     */
    private static double square(double value)
    {
        return value < 0 ? -Math.sqrt(-value) : Math.sqrt(value);
    }

    /**
     * Circle a place of the map.
     * 
     * @param commands Where to draw.
     * @param shapes Draws the shapes.
     * @param x The column of the middle, in pixels.
     * @param y The line of the middle, in pixels.
     * @param radius The radius, in pixels.
     * @param width The width of the line, in pixels.
     * @param share How much of it is drawn, from 0 to 1.
     */
    static void circle(CommandBuffer commands,
                       Shapes shapes,
                       double x,
                       double y,
                       double radius,
                       double width,
                       double share)
    {
        final int parts = (int) Math.round(PARTS * share);
        for (int pass = 0; pass < 2; pass++)
        {
            take(shapes, pass, width);
            for (int i = 0; i < parts; i++)
            {
                shapes.line(commands,
                            (float) (x + XS[i] * radius),
                            (float) (y + YS[i] * radius),
                            (float) (x + XS[i + 1] * radius),
                            (float) (y + YS[i + 1] * radius));
            }
        }
    }

    /**
     * Circle a button.
     * 
     * @param commands Where to draw.
     * @param shapes Draws the shapes.
     * @param spot The place of the button.
     * @param width The width of the line, in pixels.
     * @param share How much of it is drawn, from 0 to 1.
     */
    public static void circle(CommandBuffer commands, Shapes shapes, Spot spot, double width, double share)
    {
        final int parts = (int) Math.round(PARTS * share);
        final double x = spot.getMiddleX();
        final double y = spot.getMiddleY();
        final double radiusX = spot.width() / 2 + 2 * width;
        final double radiusY = spot.height() / 2 + 2 * width;
        for (int pass = 0; pass < 2; pass++)
        {
            take(shapes, pass, width);
            for (int i = 0; i < parts; i++)
            {
                shapes.line(commands,
                            (float) (x + square(XS[i]) * radiusX),
                            (float) (y + square(YS[i]) * radiusY),
                            (float) (x + square(XS[i + 1]) * radiusX),
                            (float) (y + square(YS[i + 1]) * radiusY));
            }
        }
    }

    /**
     * Take the color and the width of a pass: first the halo, then the line.
     * 
     * @param shapes Draws the shapes.
     * @param pass The index of the pass.
     * @param width The width of the line, in pixels.
     */
    static void take(Shapes shapes, int pass, double width)
    {
        shapes.color(pass == 0 ? HALO : COLOR).width((float) (pass == 0 ? HALO_WIDTH * width : width));
    }

    /**
     * Private constructor.
     */
    private Pencil()
    {
        throw new UnsupportedOperationException();
    }
}
