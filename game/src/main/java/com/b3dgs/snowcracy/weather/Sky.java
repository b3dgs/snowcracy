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

/**
 * What the sky does during a day.
 */
public enum Sky
{
    // CHECKSTYLE OFF: MagicNumber (the looks of each sky)
    /** The sun, and no cloud. */
    CLEAR(0, 0.9),
    /** Clouds, and nothing falls. */
    CLOUDY(0.6, 0.8),
    /** It snows, or rains where it is too warm. */
    WET(0.95, 0),
    /** It snows or rains a lot, with a strong wind. */
    STORM(1, 0);
    // CHECKSTYLE ON: MagicNumber

    /** The share of the sky under clouds. */
    private final double clouds;
    /** How thick the fog of the valley is on a cold day without wind, from 0 to 1. */
    private final double fog;

    /**
     * Create the sky.
     * 
     * @param clouds The share of the sky under clouds.
     * @param fog How thick the fog of the valley is on a cold day without wind, from 0 to 1.
     */
    Sky(double clouds, double fog)
    {
        this.clouds = clouds;
        this.fog = fog;
    }

    /**
     * Get the clouds.
     * 
     * @return The share of the sky under them, from 0 to 1.
     */
    public double getClouds()
    {
        return clouds;
    }

    /**
     * Get the fog of the valley on a cold day without wind.
     * 
     * @return How thick it is, from 0 to 1.
     */
    double getFog()
    {
        return fog;
    }

    /**
     * Tell whether something falls.
     * 
     * @return <code>true</code> for snow or rain.
     */
    public boolean isWet()
    {
        return this == WET || this == STORM;
    }
}
