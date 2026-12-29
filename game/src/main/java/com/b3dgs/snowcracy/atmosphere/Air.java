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
package com.b3dgs.snowcracy.atmosphere;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.weather.Weather;

/**
 * The air over the area as the player sees it. It follows the weather of the day with a short delay, so that nothing
 * blinks when the days pass fast.
 */
final class Air
{
    /** The gusts under which fog stays in the valley, in kilometers per hour. */
    static final double CALM = 16;
    /** The mean temperature at the level of the sea over which there is no fog in the valley, in degrees Celsius. */
    static final double MILD = 14;
    /** The water of a day of heavy snow, in millimeters. */
    private static final double HEAVY = 16;
    /** The least that is seen to fall on a wet day. */
    private static final double LEAST_FALL = 0.35;
    /** The most that is seen to fall. */
    private static final double MOST_FALL = 1.5;
    /** How fast the air follows the weather, in shares of what is left per second. */
    private static final double SPEED = 1.6;
    // CHECKSTYLE OFF: MagicNumber (a table)
    /**
     * How each sky looks: the first values of {@link AirValue}, in this order. The fog of the valley is the one of a
     * cold day without wind.
     */
    private static final double[][] LOOKS =
    {
        {
            0, 0, 0, 0.9, 0.2, 0, 1
        },
        {
            0.6, 0.1, 0.1, 0.8, 0.32, 0.25, 0.85
        },
        {
            0.95, 0.35, 0.4, 0, 0.2, 0.9, 0.62
        },
        {
            1, 1, 0.75, 0, 0.2, 1, 0.45
        }
    };
    // CHECKSTYLE ON: MagicNumber
    /** The number of values. */
    private static final int COUNT = AirValue.values().length;

    /** The values now. */
    private final double[] values = new double[COUNT];
    /** The values of the weather of the day. */
    private final double[] targets = new double[COUNT];
    /** The weather of the day, <code>null</code> before the first one. */
    private Weather weather;

    /**
     * Create the air, without weather.
     */
    Air()
    {
        super();
    }

    /**
     * Take the weather of the day.
     * 
     * @param today The weather.
     */
    void setWeather(Weather today)
    {
        if (today.equals(weather))
        {
            return;
        }
        final boolean first = weather == null;
        weather = today;
        final double[] look = LOOKS[today.sky().ordinal()];
        System.arraycopy(look, 0, targets, 0, look.length);
        if (today.gusts() >= CALM || today.sea() >= MILD)
        {
            set(AirValue.VALLEY, 0);
        }
        set(AirValue.FALL, today.sky().isWet() ? Maths.clamp(today.water() / HEAVY, LEAST_FALL, MOST_FALL) : 0);
        set(AirValue.SEA, today.sea());
        set(AirValue.GUSTS, today.gusts());
        if (first)
        {
            System.arraycopy(targets, 0, values, 0, COUNT);
        }
    }

    /**
     * Forget the weather: the next one is seen at once.
     */
    void clear()
    {
        weather = null;
    }

    /**
     * Follow the weather.
     * 
     * @param seconds The duration of the step, in seconds.
     */
    void update(double seconds)
    {
        final double share = Math.min(1, SPEED * seconds);
        for (int i = 0; i < COUNT; i++)
        {
            values[i] += (targets[i] - values[i]) * share;
        }
    }

    /**
     * Get a value.
     * 
     * @param value The value.
     * @return What it is now.
     */
    double get(AirValue value)
    {
        return values[value.ordinal()];
    }

    /**
     * Get the share of snow in what falls at an altitude.
     * 
     * @param altitude The altitude, in meters.
     * @return The share, from 0 for rain to 1 for snow.
     */
    double getSnowShare(double altitude)
    {
        return weather.getSnowShare(altitude, get(AirValue.SEA));
    }

    /**
     * Set a value of the weather of the day.
     * 
     * @param value The value.
     * @param target What it is.
     */
    private void set(AirValue value, double target)
    {
        targets[value.ordinal()] = target;
    }
}
