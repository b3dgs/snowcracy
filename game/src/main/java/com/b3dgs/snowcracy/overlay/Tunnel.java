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
package com.b3dgs.snowcracy.overlay;

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * The clear tunnel of a moving carpet seen from above: the map has it empty, and the skiers have its glass over them.
 */
public final class Tunnel
{
    /** Its width, in units of the marks of the map: a skier fits in. */
    public static final double WIDTH = 15;
    /** How far its middle is above the belt, in units: half of a skier. */
    public static final double RAISE = 5.5;
    /** The meters between two hoops. */
    private static final double SPACE = 40;
    /** The fewest parts between hoops. */
    private static final int FEWEST = 3;
    /** The color of its edge. */
    private static final int EDGE = 0xFF35516E;
    /** The color of the glass over the snow. */
    private static final int GLASS = 0xFFD3EAFA;
    /** The color of the hoops. */
    private static final int HOOP = 0xFF7C9DBA;
    /** The color of the belt. */
    private static final int BELT = 0xFF3A4152;
    /** The width of the edge, in units. */
    private static final double EDGE_WIDTH = 1.4;
    /** The width of a hoop, in units. */
    private static final double HOOP_WIDTH = 1.2;
    /** The width of the belt, in units. */
    private static final double BELT_WIDTH = 4;

    /**
     * Nothing to create.
     */
    private Tunnel()
    {
        super();
    }

    /**
     * Get the parts of a tunnel, with a hoop at both ends of each one: they do not depend on how close it is seen.
     * 
     * @param length The length on the ground, in meters.
     * @return The number of parts.
     */
    public static int getParts(double length)
    {
        return Math.max(FEWEST, (int) Math.round(length / SPACE));
    }

    /**
     * Draw an empty tunnel.
     * 
     * @param pen Keeps the shapes.
     * @param route The line of the belt.
     * @param length Its length on the ground, in meters.
     * @param unit The pixels for a unit.
     */
    static void draw(Sketch pen, Route route, double length, double unit)
    {
        final int last = route.size() - 1;
        final double raise = RAISE * unit;
        final double fromX = route.getX(0);
        final double fromY = route.getY(0) - raise;
        final double x = route.getX(last) - fromX;
        final double y = route.getY(last) - raise - fromY;
        final Outline middle = Outline.line(fromX, fromY, fromX + x, fromY + y);
        pen.draw(middle, Placement.NONE, WIDTH * unit, EDGE);
        pen.draw(middle, Placement.NONE, (WIDTH - 2 * EDGE_WIDTH) * unit, GLASS);
        pen.draw(middle, Placement.NONE, BELT_WIDTH * unit, BELT);
        final double side = (WIDTH - 2 * EDGE_WIDTH) * unit / 2 / Math.max(1, Maths.length(x, y));
        final int parts = getParts(length);
        final OutlineBuilder hoops = new OutlineBuilder();
        for (int i = 0; i <= parts; i++)
        {
            final double share = (double) i / parts;
            final double hoopX = fromX + share * x;
            final double hoopY = fromY + share * y;
            hoops.move(hoopX - side * y, hoopY + side * x).line(hoopX + side * y, hoopY - side * x);
        }
        pen.draw(hoops.build(false), Placement.NONE, HOOP_WIDTH * unit, HOOP);
    }
}
