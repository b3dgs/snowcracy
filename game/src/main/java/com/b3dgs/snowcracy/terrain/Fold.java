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
package com.b3dgs.snowcracy.terrain;

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * The fold between two panels of the map: the ground of a new panel goes on from the one of a first panel, so that the
 * landscape shows no seam.
 * 
 * <p>
 * Each panel keeps its own ground, with its places in sides of its own area. The far ground of a picture shows more of
 * it than the front: a side of the picture is a line that leans in the area, and a place of the new panel is at a
 * distance from the same place of the first one that grows to the back.
 * </p>
 */
public final class Fold
{
    // CHECKSTYLE OFF: MagicNumber (widths of the ground that joins two panels, each read once beside what it is)

    /** How much more of the ground a picture shows with the distance. */
    public static final double DEPTH = 0.42;
    /** What a picture shows at the front, in sides of the area. */
    public static final double WIDTH = 1920 / 2840.0;
    /** Width of the ground kept as it is on the first panel, inside the new one. */
    private static final double KEPT = 0.012;
    /** Width of the ground that turns from a panel to the other one. */
    private static final double TURN = 0.17;
    /** Place of the far valley between the panels, from the fold. */
    private static final double GAP = 0.19;
    /** Searches of a place of the valley line, which is not straight. */
    private static final int SEARCHES = 3;

    /**
     * Get what a picture shows of the ground.
     * 
     * @param v The place from front to back, in sides of the area.
     * @return The width, in sides of the area.
     */
    static double getWidth(double v)
    {
        return WIDTH * (1 + DEPTH * v);
    }

    /** The ground of the first panel. */
    private final Terrain first;
    /** The side of the new panel: 1 at the right of the first one, -1 at its left. */
    private final int side;
    /** Whether a deep valley lies between both. */
    private final boolean valley;

    /**
     * Create the fold.
     * 
     * @param first The ground of the first panel.
     * @param side The side of the new panel: 1 at the right of the first one, -1 at its left.
     * @param gap <code>true</code> for a deep valley between both, <code>false</code> for a range that goes on.
     */
    public Fold(Terrain first, int side, boolean gap)
    {
        super();
        this.first = first;
        this.side = side;
        valley = gap;
    }

    /**
     * Get the ground of the first panel.
     * 
     * @return The ground.
     */
    Terrain getFirst()
    {
        return first;
    }

    /**
     * Get the side of the new panel.
     * 
     * @return 1 at the right of the first one, -1 at its left.
     */
    public int getSide()
    {
        return side;
    }

    /**
     * Tell whether a deep valley lies between both panels.
     * 
     * @return <code>true</code> for a valley.
     */
    boolean hasGap()
    {
        return valley;
    }

    /**
     * Get the place from left to right of the middle of the valley between both panels.
     * 
     * @param v The place from front to back.
     * @return The place on the new panel.
     */
    double getGap(double v)
    {
        return 0.5 - side * (getWidth(v) / 2 - GAP);
    }

    /**
     * Get the place on the first panel of a place of the new one.
     * 
     * @param u The place from left to right on the new panel.
     * @param v The place from front to back, the same on both.
     * @return The place from left to right on the first panel.
     */
    public double getFirstU(double u, double v)
    {
        return u + side * getWidth(v);
    }

    /**
     * Get the place on the new panel of a place of the first one.
     * 
     * @param u The place from left to right on the first panel.
     * @param v The place from front to back, the same on both.
     * @return The place from left to right on the new panel.
     */
    public double getNewU(double u, double v)
    {
        return u - side * getWidth(v);
    }

    /**
     * Get how far a place is in the new panel.
     * 
     * @param u The place from left to right on the new panel.
     * @param v The place from front to back.
     * @return The distance from the fold, in sides of the area, under 0 on the first panel.
     */
    public double getInside(double u, double v)
    {
        return getWidth(v) / 2 + side * (u - 0.5);
    }

    /**
     * Get how much the ground of a place is the one of the first panel.
     * 
     * @param u The place from left to right on the new panel.
     * @param v The place from front to back.
     * @return The share, from 1 at the fold to 0 farther in the new panel.
     */
    double getShare(double u, double v)
    {
        // The first panel knows less of the farthest ranges beside it.
        final double turn = Maths.mix(TURN, TURN / 2, Maths.smooth(2, 3.2, v));
        return Maths.smooth(KEPT + turn, KEPT, getInside(u, v));
    }

    /**
     * Join the line of the valley.
     * 
     * @param u The place from left to right on the new panel.
     * @param own The place of the line from front to back in the new panel, alone.
     * @return The place from front to back.
     */
    double joinValley(double u, double own)
    {
        double line = own;
        for (int i = 0; i < SEARCHES; i++)
        {
            line = first.getValley(getFirstU(u, line));
        }
        return Maths.mix(own, line, getShare(u, line));
    }
}
