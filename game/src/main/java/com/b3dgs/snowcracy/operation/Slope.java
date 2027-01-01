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
package com.b3dgs.snowcracy.operation;

import java.util.Arrays;
import java.util.function.IntToDoubleFunction;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.terrain.Terrain;
import com.b3dgs.snowcracy.weather.SnowDay;
import com.b3dgs.snowcracy.weather.SnowQuality;
import com.b3dgs.snowcracy.weather.Snowpack;

/**
 * The ground under a run or under a lift, read once.
 */
final class Slope
{
    /** The altitudes of its points, in meters. */
    private final double[] altitudes;
    /** The exposures of its points. */
    private final Exposure[] exposures;
    /** The depths of the snow on its points, in centimeters. */
    private final double[] depths;

    /**
     * Read the ground.
     * 
     * @param terrain The ground.
     * @param xs The places of the points from left to right, in meters.
     * @param ys The places of the points from front to back, in meters.
     */
    Slope(Terrain terrain, double[] xs, double[] ys)
    {
        super();
        altitudes = new double[xs.length];
        exposures = new Exposure[xs.length];
        depths = new double[xs.length];
        for (int i = 0; i < xs.length; i++)
        {
            altitudes[i] = terrain.getAltitude(xs[i] / Terrain.SIZE, ys[i] / Terrain.SIZE);
            exposures[i] = terrain.getExposure(xs[i], ys[i]);
        }
    }

    /**
     * Get the snow that a share of the points has.
     * 
     * @param snowpack The snow.
     * @param cover The share, from 0 to 1.
     * @param made The snow made on each point, in centimeters.
     * @return The depth, in centimeters: the other points have less.
     */
    double getDepth(Snowpack snowpack, double cover, IntToDoubleFunction made)
    {
        for (int i = 0; i < depths.length; i++)
        {
            depths[i] = snowpack.getDepth(altitudes[i], exposures[i]) + made.applyAsDouble(i);
        }
        Arrays.sort(depths);
        return depths[Maths.clamp((int) ((1 - cover) * depths.length), 0, depths.length - 1)];
    }

    /**
     * Get the direction most of its points look at.
     * 
     * @return The exposure, the first one of equal counts.
     */
    Exposure getExposure()
    {
        final Exposure[] all = Exposure.values();
        final int[] counts = new int[all.length];
        Exposure most = all[0];
        for (final Exposure exposure : exposures)
        {
            counts[exposure.ordinal()]++;
        }
        for (final Exposure exposure : all)
        {
            if (counts[exposure.ordinal()] > counts[most.ordinal()])
            {
                most = exposure;
            }
        }
        return most;
    }

    /**
     * Get the mean altitude of the side it mostly looks at.
     * 
     * @return The altitude, in meters.
     */
    double getAltitude()
    {
        final Exposure side = getExposure();
        double sum = 0;
        int count = 0;
        for (int i = 0; i < altitudes.length; i++)
        {
            if (exposures[i] == side)
            {
                sum += altitudes[i];
                count++;
            }
        }
        return sum / count;
    }

    /**
     * Get how the snow is at an hour, on the side it mostly looks at and at the mean altitude of this side. One place
     * is taken for all, since the most common snow of all the points would go back and forth.
     * 
     * @param snow The snow, hour by hour.
     * @param hour The hour.
     * @return The quality.
     */
    SnowQuality getQuality(SnowDay snow, int hour)
    {
        return snow.getRunQuality(getAltitude(), getExposure(), hour);
    }
}
