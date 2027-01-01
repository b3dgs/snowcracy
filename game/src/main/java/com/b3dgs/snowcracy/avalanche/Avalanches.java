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
package com.b3dgs.snowcracy.avalanche;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.terrain.Terrain;
import com.b3dgs.snowcracy.weather.Snowpack;
import com.b3dgs.snowcracy.weather.Weather;

/**
 * Follows the danger of avalanches on a mountain, as the bulletin of each day: the snow that fell or was moved by the
 * wind in the last days and did not settle yet, the thaw, and how steep the slopes are.
 */
public final class Avalanches
{
    /** The name in a saved game of the unstable snow. */
    private static final String SNOW_KEY = "unstable";
    /** The heights the danger is read at, in shares of the mountain: the highest slopes and those under them. */
    private static final double[] HEIGHTS =
    {
        0.9, 0.6
    };
    /** The exposures. */
    private static final Exposure[] EXPOSURES = Exposure.values();
    /** The places read on each side to measure the slopes. */
    private static final int PLACES = 64;

    /** What it follows. */
    private final AvalancheRules rules;
    /** The altitudes the danger is read at, in meters. */
    private final double[] altitudes = new double[HEIGHTS.length];
    /** The snow not settled yet this morning at each altitude, in centimeters. */
    private final double[] unstable = new double[HEIGHTS.length];
    /** What the steepness of the mountain multiplies the danger by. */
    private final double steepness;

    /**
     * Create the danger on a ground without snow.
     * 
     * @param rules What it follows.
     * @param terrain The ground.
     */
    public Avalanches(AvalancheRules rules, Terrain terrain)
    {
        super();
        this.rules = rules;
        final double rise = terrain.getSettings().maxHeight() - terrain.getBase();
        for (int i = 0; i < HEIGHTS.length; i++)
        {
            altitudes[i] = terrain.getBase() + HEIGHTS[i] * rise;
        }
        steepness = Maths.mix(rules.gentle(), rules.sheer(), getSteepShare(terrain, altitudes[1], rules.steep()));
    }

    /**
     * Get the share of the high ground that is steep.
     * 
     * @param terrain The ground.
     * @param altitude The altitude the high ground starts at, in meters.
     * @param steep The slope, in percent.
     * @return The share, from 0 to 1.
     */
    private static double getSteepShare(Terrain terrain, double altitude, double steep)
    {
        int high = 0;
        int slopes = 0;
        for (int i = 0; i < PLACES * PLACES; i++)
        {
            final int row = i / PLACES;
            final double u = (i % PLACES + 1.0 / 2) / PLACES;
            final double v = (row + 1.0 / 2) / PLACES;
            if (terrain.getAltitude(u, v) >= altitude)
            {
                high++;
                if (terrain.getSlope(u * Terrain.SIZE, v * Terrain.SIZE) >= steep)
                {
                    slopes++;
                }
            }
        }
        return (double) slopes / Math.max(1, high);
    }

    /**
     * Let a day pass.
     * 
     * @param weather The weather of the day.
     */
    public void update(Weather weather)
    {
        for (int i = 0; i < unstable.length; i++)
        {
            unstable[i] = getUnstable(i, weather);
        }
    }

    /**
     * Get the danger of a day.
     * 
     * @param weather The weather of the day.
     * @param snowpack The snow of the morning.
     * @return The level, the highest one of the mountain.
     */
    public DangerLevel getLevel(Weather weather, Snowpack snowpack)
    {
        double most = 0;
        for (int i = 0; i < unstable.length; i++)
        {
            final double snow = getUnstable(i, weather);
            final double fallen = Snowpack.getFall(weather, altitudes[i]);
            final double rain = weather.getWater(altitudes[i]) * (1 - weather.getSnowShare(altitudes[i]));
            for (final Exposure exposure : EXPOSURES)
            {
                if (snowpack.getDepth(altitudes[i], exposure) + fallen >= rules.ground())
                {
                    final double water = rain + Snowpack.getThaw(weather, altitudes[i], exposure);
                    most = Math.max(most, snow + rules.thaw() * water);
                }
            }
        }
        return rules.getLevel(most * steepness);
    }

    /**
     * Get the snow that is not settled during a day.
     * 
     * @param index The index of the altitude.
     * @param weather The weather of the day.
     * @return The snow, in centimeters.
     */
    private double getUnstable(int index, Weather weather)
    {
        final double altitude = altitudes[index];
        final double left = unstable[index] * (weather.getTemperature(altitude) > 0 ? rules.mild() : rules.settling());
        final double over = weather.getGusts(altitude) - rules.calm();
        final double wind = Maths.clamp(over / (rules.gale() - rules.calm()), 0, 1);
        return (left + Snowpack.getFall(weather, altitude)) * (1 + wind * rules.drift());
    }

    /**
     * Write the danger for a saved game.
     * 
     * @param file Where to write.
     */
    public void write(StateWriter file)
    {
        file.put(SNOW_KEY, unstable);
    }

    /**
     * Read the danger again from a saved game.
     * 
     * @param file What was written.
     * @param snowpack The snow: an older game takes its fresh snow as the one that is not settled.
     * @throws IllegalArgumentException If it does not fit.
     */
    public void read(StateReader file, Snowpack snowpack)
    {
        if (file.has(SNOW_KEY))
        {
            file.fill(SNOW_KEY, unstable);
        }
        else
        {
            for (int i = 0; i < unstable.length; i++)
            {
                unstable[i] = snowpack.getFresh(altitudes[i], Exposure.NORTH);
            }
        }
    }
}
