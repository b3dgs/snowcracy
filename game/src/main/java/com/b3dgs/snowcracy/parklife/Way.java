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
package com.b3dgs.snowcracy.parklife;

import java.util.List;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.snowpark.Fixture;
import com.b3dgs.snowcracy.snowpark.ParkPlan;

/**
 * The way of a rider on the snow, from a place to the start of a feature or to the bottom, beside the other ones.
 */
final class Way
{
    /** The share of the way before which a rider goes straight, for each try. */
    private static final double[] STARTS =
    {
        0, 0.35, 0
    };
    /** The share after which it goes straight. */
    private static final double[] ENDS =
    {
        1, 1, 0.6
    };
    /** The distance between two places that are checked, in meters. */
    private static final double STEP = 2;
    /** The room for a rider, in meters. */
    private static final double ROOM = 1;

    /** Where it starts along the slope. */
    private double fromX;
    /** Where it starts across the slope. */
    private double fromY;
    /** Where it ends along the slope. */
    private double toX;
    /** Where it ends across the slope. */
    private double toY;
    /** The try that is used. */
    private int bend;

    /**
     * Create an empty way.
     */
    Way()
    {
        super();
    }

    /**
     * Set the ends.
     * 
     * @param x Where it starts along the slope, in meters.
     * @param y Where it starts across the slope.
     * @param nextX Where it ends along the slope.
     * @param nextY Where it ends across the slope.
     */
    void set(double x, double y, double nextX, double nextY)
    {
        fromX = x;
        fromY = y;
        toX = nextX;
        toY = nextY;
        bend = 0;
    }

    /**
     * Find a bend that goes beside all the features.
     * 
     * @param fixtures The features.
     * @return <code>false</code> if there is none.
     */
    boolean find(List<Fixture> fixtures)
    {
        for (bend = 0; bend < STARTS.length; bend++)
        {
            if (isFree(fixtures))
            {
                return true;
            }
        }
        bend = 0;
        return false;
    }

    /**
     * Tell whether the way goes beside all the features.
     * 
     * @param fixtures The features.
     * @return <code>true</code> if it does.
     */
    private boolean isFree(List<Fixture> fixtures)
    {
        for (int i = 0; i < fixtures.size(); i++)
        {
            final Fixture fixture = fixtures.get(i);
            final double left = fixture.ty() * ParkPlan.CELL - ROOM;
            final double right = fixture.getEndY() * ParkPlan.CELL + ROOM;
            final double last = Math.min(toX, fixture.getEndX() * ParkPlan.CELL);
            for (double x = Math.max(fromX, fixture.tx() * ParkPlan.CELL); x < last; x += STEP)
            {
                final double y = getY(x);
                if (y > left && y < right)
                {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Get the place across the slope.
     * 
     * @param x The place along the slope, in meters.
     * @return The place across, in meters.
     */
    double getY(double x)
    {
        return Maths.mix(fromY, toY, Maths.smooth(STARTS[bend], ENDS[bend], getShare(x)));
    }

    /**
     * Get the part of the way that is done.
     * 
     * @param x The place along the slope, in meters.
     * @return From 0 to 1.
     */
    double getShare(double x)
    {
        return Maths.clamp((x - fromX) / Math.max(1, toX - fromX), 0, 1);
    }

    /**
     * Tell whether it is over.
     * 
     * @param x The place along the slope, in meters.
     * @return <code>true</code> at its end.
     */
    boolean isOver(double x)
    {
        return x >= toX;
    }
}
