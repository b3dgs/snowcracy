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
package com.b3dgs.snowcracy.weather;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * The weather of a day over the whole area.
 * 
 * @param sky What the sky does.
 * @param sea The mean temperature at the level of the sea, in degrees Celsius.
 * @param lapse The degrees lost for each kilometer up.
 * @param water What falls at {@link Climate#REFERENCE}, in millimeters of water.
 * @param gain The share of water gained for each kilometer up.
 * @param gusts The strongest gusts at {@link Climate#REFERENCE}, in kilometers per hour.
 */
public record Weather(Sky sky, double sea, double lapse, double water, double gain, double gusts)
{
    /** The gusts that blow the fog away, in kilometers per hour. */
    public static final double CALM = 16;
    /** The temperature at sea level that clears the fog, in degrees. */
    public static final double MILD = 14;

    /** The name in a saved game of: sky. */
    private static final String SKY_KEY = "sky";
    /** The name in a saved game of: sea. */
    private static final String SEA_KEY = "sea";
    /** The name in a saved game of: lapse. */
    private static final String LAPSE_KEY = "lapse";
    /** The name in a saved game of: water. */
    private static final String WATER_KEY = "water";
    /** The name in a saved game of: gain. */
    private static final String GAIN_KEY = "gain";
    /** The name in a saved game of: gusts. */
    private static final String GUSTS_KEY = "gusts";
    /** The meters of a kilometer. */
    private static final double KILOMETER = 1000;
    /** The temperature under which only snow falls. */
    private static final double SNOW = 0;
    /** The temperature over which only rain falls. */
    private static final double RAIN = 2;
    /** The share of what falls that is left at the lowest altitudes, at least. */
    private static final double LEAST_WATER = 0.3;
    /** The share of the wind that is left at the lowest altitudes, at least. */
    private static final double LEAST_WIND = 0.5;
    /** The share of wind gained for each kilometer up. */
    private static final double WIND_GAIN = 0.3;
    /** The share of snow from which it snows rather than rains. */
    private static final double HALF = 0.5;

    /**
     * Get the mean temperature at an altitude.
     * 
     * @param altitude The altitude, in meters.
     * @return The temperature, in degrees Celsius.
     */
    public double getTemperature(double altitude)
    {
        return sea - lapse * altitude / KILOMETER;
    }

    /**
     * Get what falls at an altitude, snow or rain.
     * 
     * @param altitude The altitude, in meters.
     * @return The water, in millimeters.
     */
    public double getWater(double altitude)
    {
        return water * Math.max(LEAST_WATER, 1 + gain * (altitude - Climate.REFERENCE) / KILOMETER);
    }

    /**
     * Get the share of snow in what falls at an altitude.
     * 
     * @param altitude The altitude, in meters.
     * @return The share, from 0 for rain to 1 for snow.
     */
    public double getSnowShare(double altitude)
    {
        return getSnowShare(altitude, sea);
    }

    /**
     * Get the share of snow in what falls at an altitude, with another temperature at the level of the sea.
     * 
     * @param altitude The altitude, in meters.
     * @param level The temperature at the level of the sea, in degrees Celsius.
     * @return The share, from 0 for rain to 1 for snow.
     */
    public double getSnowShare(double altitude, double level)
    {
        return 1 - Maths.clamp((level - lapse * altitude / KILOMETER - SNOW) / (RAIN - SNOW), 0, 1);
    }

    /**
     * Tell whether it snows at an altitude, rather than rains.
     * 
     * @param altitude The altitude, in meters.
     * @return <code>true</code> if it snows.
     */
    public boolean isSnow(double altitude)
    {
        return sky.isWet() && getSnowShare(altitude) >= HALF;
    }

    /**
     * Get the fog of the valley: it comes on a cold day without wind, and goes with the snow and the rain.
     * 
     * @return How thick it is, from 0 to 1.
     */
    public double getFog()
    {
        return gusts < CALM && sea < MILD ? sky.getFog() : 0;
    }

    /**
     * Get the strongest gusts at an altitude: the wind is stronger up there.
     * 
     * @param altitude The altitude, in meters.
     * @return The gusts, in kilometers per hour.
     */
    public double getGusts(double altitude)
    {
        return getGusts(altitude, gusts);
    }

    /**
     * Get the strongest gusts at an altitude, for a wind that changes.
     * 
     * @param altitude The altitude, in meters.
     * @param level The gusts at {@link Climate#REFERENCE}, in kilometers per hour.
     * @return The gusts, in kilometers per hour.
     */
    public static double getGusts(double altitude, double level)
    {
        return level * Math.max(LEAST_WIND, 1 + WIND_GAIN * (altitude - Climate.REFERENCE) / KILOMETER);
    }

    /**
     * Write the weather for a saved game.
     * 
     * @param file Where to write.
     */
    void write(StateWriter file)
    {
        file.put(SKY_KEY, sky);
        file.put(SEA_KEY, sea);
        file.put(LAPSE_KEY, lapse);
        file.put(WATER_KEY, water);
        file.put(GAIN_KEY, gain);
        file.put(GUSTS_KEY, gusts);
    }

    /**
     * Read a weather from a saved game.
     * 
     * @param file What was written.
     * @param missing What is taken for the missing values.
     * @return The weather.
     */
    static Weather read(StateReader file, Weather missing)
    {
        return new Weather(file.getEnum(SKY_KEY, missing.sky),
                           file.getDouble(SEA_KEY, missing.sea),
                           file.getDouble(LAPSE_KEY, missing.lapse),
                           file.getDouble(WATER_KEY, missing.water),
                           file.getDouble(GAIN_KEY, missing.gain),
                           file.getDouble(GUSTS_KEY, missing.gusts));
    }
}
