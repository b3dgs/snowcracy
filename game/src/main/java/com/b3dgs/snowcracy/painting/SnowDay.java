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
package com.b3dgs.snowcracy.painting;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.terrain.SnowDepths;

/**
 * The snow of a day made ready to be read once for each pixel, for the sides a {@link SnowCover} knows.
 */
final class SnowDay
{
    /** The steps from one side to the opposite one, for each of the two directions: an odd count has a flat middle. */
    private static final int STEPS = 11;
    /** The side of flat ground. */
    static final int FLAT = getSide(0, 0);

    /**
     * Get the index of a side.
     * 
     * @param north How much it looks at the north, from -1 to 1.
     * @param east How much it looks at the east, from -1 to 1.
     * @return The index.
     */
    static int getSide(double north, double east)
    {
        return getStep(north) * STEPS + getStep(east);
    }

    /**
     * Get the step of a share.
     * 
     * @param share The share, from -1 to 1.
     * @return The step, from 0.
     */
    private static int getStep(double share)
    {
        return (int) Math.round((share + 1) / 2 * (STEPS - 1));
    }

    /**
     * Get the share of a step.
     * 
     * @param step The step, from 0.
     * @return The share, from -1 to 1.
     */
    private static double getShare(int step)
    {
        return 2.0 * step / (STEPS - 1) - 1;
    }

    /** The snow. */
    private final SnowDepths snow;
    /** The number of altitudes. */
    private final int size;
    /** The depths, in centimeters, by side then by altitude. */
    private final float[] depths;

    /**
     * Create the snow of a day.
     * 
     * @param snow The snow.
     */
    SnowDay(SnowDepths snow)
    {
        super();
        this.snow = snow;
        size = snow.size();
        depths = new float[STEPS * STEPS * size];
        for (int i = 0; i < depths.length; i++)
        {
            final int side = i / size;
            final double north = getShare(side / STEPS);
            final double east = getShare(side % STEPS);
            final double length = Math.max(1, Maths.length(north, east));
            depths[i] = (float) snow.getDepth(i % size, north / length, east / length);
        }
    }

    /**
     * Get the depth of the snow.
     * 
     * @param altitude The altitude, in meters.
     * @param side The index of the side.
     * @return The depth, in centimeters.
     */
    double getDepth(double altitude, int side)
    {
        final double place = snow.getPlace(altitude);
        final int index = Math.min((int) place, size - 2);
        final int cell = side * size + index;
        return Maths.mix(depths[cell], depths[cell + 1], place - index);
    }

    /**
     * Get the snow on the trees.
     * 
     * @param altitude The altitude, in meters.
     * @return The snow, from 0 for none to 1 for trees all white.
     */
    double getTrees(double altitude)
    {
        final double place = snow.getPlace(altitude);
        final int index = Math.min((int) place, size - 2);
        return Maths.mix(snow.getTrees(index), snow.getTrees(index + 1), place - index);
    }
}
