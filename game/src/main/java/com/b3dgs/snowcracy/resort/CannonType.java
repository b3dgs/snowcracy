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
package com.b3dgs.snowcracy.resort;

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * The models of snow cannons, from the oldest to the one that works in any weather.
 */
public enum CannonType
{
    // CHECKSTYLE OFF: MagicNumber (the figures of each model, named by the record they fill)
    /** An old gun on the ground, which breaks the water with much compressed air. */
    AIR_WATER_GUN("cannon.air_water_gun", new Figures(40, -4, 3, 12, 45, 45)),
    /** A lance, 9 m high: it needs little power, but the wind takes its snow away. */
    LANCE("cannon.lance", new Figures(40, -3, 2, 15, 8, 35)),
    /** A fan gun on wheels. */
    FAN_GUN("cannon.fan_gun", new Figures(80, -3, 5, 26, 15, 50)),
    /** A large automatic fan gun on a tower. */
    FAN_TOWER("cannon.fan_tower", new Figures(90, -2, 6, 43, 23, 60)),
    /** A container that makes ice flakes in any weather, for one place. */
    SNOW_FACTORY("cannon.snow_factory", new Figures(0, 100, 4, 4, 180, 200));

    /** The wet-bulb temperature where a cannon gives the most, in °C. */
    private static final double COLDEST = -12;
    /** The length of run that the groomers serve from a single machine, in meters. */
    private static final double SERVED = 250;

    /** The key of its name. */
    private final String key;
    /** What it can do. */
    private final Figures figures;

    /**
     * Create the model.
     * 
     * @param key The key of its name.
     * @param figures What it can do.
     */
    CannonType(String key, Figures figures)
    {
        this.key = key;
        this.figures = figures;
    }

    /**
     * Get the key of its name in the strings.
     * 
     * @return The key.
     */
    public String getKey()
    {
        return key;
    }

    /**
     * Get what it can do.
     * 
     * @return The figures.
     */
    public Figures getFigures()
    {
        return figures;
    }

    /**
     * Tell whether several of them stand along a run, rather than a single one.
     * 
     * @return <code>true</code> if they do.
     */
    public boolean isLine()
    {
        return figures.spacing > 0;
    }

    /**
     * Tell whether it works in any weather.
     * 
     * @return <code>true</code> if it does.
     */
    public boolean isAnyWeather()
    {
        return this == SNOW_FACTORY;
    }

    /**
     * Get the length of run that one of them covers.
     * 
     * @return The length, in meters.
     */
    public double getReach()
    {
        return isLine() ? figures.spacing : SERVED;
    }

    /**
     * Get the water that one of them turns into snow.
     * 
     * @param wetBulb The wet-bulb temperature, in °C.
     * @return The water, in cubic meters an hour, 0 when it is too mild.
     */
    public double getWater(double wetBulb)
    {
        final double water;
        if (wetBulb > figures.start)
        {
            water = 0;
        }
        else
        {
            final double cold = Maths.clamp((figures.start - wetBulb) / (figures.start - COLDEST), 0, 1);
            water = Maths.mix(figures.leastWater, figures.mostWater, cold);
        }
        return water;
    }

    /**
     * What a model can do.
     * 
     * @param spacing The distance between two of them, in meters, 0 for a single one.
     * @param start The highest wet-bulb temperature it works at, in °C.
     * @param leastWater The water it uses at this temperature, in cubic meters an hour.
     * @param mostWater The water it uses in the cold, in cubic meters an hour.
     * @param power The electric power it needs, compressed air included, in kilowatts.
     * @param gusts The strongest gusts it works in, in km/h.
     */
    public record Figures(double spacing, double start, double leastWater, double mostWater, double power, double gusts)
    {
        // Values only.
    }
}
