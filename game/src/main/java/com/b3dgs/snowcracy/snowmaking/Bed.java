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
package com.b3dgs.snowcracy.snowmaking;

import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.terrain.Terrain;
import com.b3dgs.snowcracy.weather.Snowpack;

/**
 * The ground of a run, with the snow made on it.
 */
final class Bed
{
    /** The name of the snow made in a saved game. */
    private static final String WATER_KEY = "water";

    /** The altitudes of its points, in meters. */
    private final double[] altitudes;
    /** The exposures of its points. */
    private final Exposure[] exposures;
    /** The length of run around each point, in meters. */
    private final double[] lengths;
    /** The snow made on each point, in millimeters of water. */
    private final double[] water;

    /**
     * Read the ground.
     * 
     * @param terrain The ground of the area.
     * @param path The line of the run.
     */
    Bed(Terrain terrain, Path path)
    {
        super();
        final int size = path.size();
        altitudes = new double[size];
        exposures = new Exposure[size];
        lengths = new double[size];
        water = new double[size];
        for (int i = 0; i < size; i++)
        {
            altitudes[i] = terrain.getAltitude(path.getX(i) / Terrain.SIZE, path.getY(i) / Terrain.SIZE);
            exposures[i] = terrain.getExposure(path.getX(i), path.getY(i));
            if (i > 0)
            {
                final double half = path.getPoint(i).getDistance(path.getPoint(i - 1)) / 2;
                lengths[i - 1] += half;
                lengths[i] += half;
            }
        }
    }

    /**
     * Let the snow made thaw: the heat of the day first thaws the snow that fell on it.
     * 
     * @param snowpack The snow that fell, after the day.
     */
    void thaw(Snowpack snowpack)
    {
        for (int i = 0; i < water.length; i++)
        {
            if (water[i] > 0)
            {
                water[i] = Math.max(0, water[i] - snowpack.getHeat(altitudes[i], exposures[i]));
            }
        }
    }

    /**
     * Add snow on a point.
     * 
     * @param index The index of the point.
     * @param amount The snow, in millimeters of water.
     */
    void add(int index, double amount)
    {
        water[index] += amount;
    }

    /**
     * Write the snow made for a saved game.
     * 
     * @param file Where to write.
     */
    void write(StateWriter file)
    {
        file.put(WATER_KEY, water);
    }

    /**
     * Read the snow made again from a saved game.
     * 
     * @param file What was written.
     * @throws IllegalArgumentException If it does not fit.
     */
    void read(StateReader file)
    {
        file.fill(WATER_KEY, water);
    }

    /**
     * Get the snow made on a point.
     * 
     * @param index The index of the point.
     * @return The snow, in millimeters of water.
     */
    double getWater(int index)
    {
        return water[index];
    }

    /**
     * Get the snow that fell on a point.
     * 
     * @param snowpack The snow that fell.
     * @param index The index of the point.
     * @return The depth, in centimeters.
     */
    double getFallen(Snowpack snowpack, int index)
    {
        return snowpack.getDepth(altitudes[index], exposures[index]);
    }

    /**
     * Get the altitude of a point.
     * 
     * @param index The index of the point.
     * @return The altitude, in meters.
     */
    double getAltitude(int index)
    {
        return altitudes[index];
    }

    /**
     * Get the length of run around a point.
     * 
     * @param index The index of the point.
     * @return The length, in meters.
     */
    double getLength(int index)
    {
        return lengths[index];
    }
}
