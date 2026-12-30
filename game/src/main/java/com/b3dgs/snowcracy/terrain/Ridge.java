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
import com.b3dgs.snowcracy.terrain.Massif.Summit;

/**
 * The ridge between an area and the one of the opposite valley. From there the same summits are seen from behind: what
 * is at the left on a side is at the right on the other one, and the exposure is the opposite one.
 * 
 * @param first The ground of the first side.
 */
public record Ridge(Terrain first)
{
    // CHECKSTYLE OFF: MagicNumber (the ground both sides share, each read once beside what it is)

    /** The place of a line of the area on the other side: what they add up to, twice the middle of the summits. */
    private static final double TWICE = 1.44;
    /** Where the ground starts to turn into the one of the other side, before the ridge. */
    private static final double START = 0.1;
    /** Where it is the one of the other side, before the ridge. */
    private static final double END = 0.015;

    /**
     * Get the place of a point on the other side.
     * 
     * @param u The place from left to right.
     * @return The place from left to right.
     */
    public static double getOtherU(double u)
    {
        return 1 - u;
    }

    /**
     * Get the place of a point on the other side.
     * 
     * @param v The place from front to back.
     * @return The place from front to back.
     */
    public static double getOtherV(double v)
    {
        return TWICE - v;
    }

    /**
     * Get the summits as they are seen from this side.
     * 
     * @return The summits, from left to right.
     */
    Summit[] getSummits()
    {
        final Summit[] summits = first.getMassif().getSummits();
        final int count = summits.length;
        final Summit[] turned = new Summit[count];
        for (int i = 0; i < count; i++)
        {
            final Summit summit = summits[count - 1 - i];
            // A pass is told by the summit at its left.
            final double pass = i < count - 1 ? summits[count - 2 - i].pass() : 0;
            turned[i] = new Summit(getOtherU(summit.u()), getOtherV(summit.v()), summit.height(), pass);
        }
        return turned;
    }

    /**
     * Get how much the ground of a place is the one of the first side.
     * 
     * @param u The place from left to right on this side.
     * @param v The place from front to back on this side.
     * @return The share, 1 from the ridge to the back.
     */
    double getShare(double u, double v)
    {
        final double crest = getOtherV(first.getMassif().getCrestV(getOtherU(u)));
        return Maths.smooth(crest - START, crest - END, v);
    }
}
