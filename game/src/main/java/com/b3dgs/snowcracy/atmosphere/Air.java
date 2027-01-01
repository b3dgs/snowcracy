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
    /** The water of a day of heavy snow, in millimeters. */
    private static final double HEAVY = 16;
    /** The least that is seen to fall on a wet day. */
    private static final double LEAST_FALL = 0.35;
    /** The most that is seen to fall. */
    private static final double MOST_FALL = 1.5;
    /** How fast the air follows the weather, in shares of what is left per second. */
    private static final double SPEED = 1.6;
    /** How long a weather is shown before the next one, in seconds: the days may pass faster, and the air be slower. */
    private static final double SHOWN = 2;
    /** The gusts from which the wind is seen, in kilometers per hour. */
    private static final double BREEZE = 30;
    /** The gusts of the strongest wind shown, in kilometers per hour. */
    private static final double GALE = 90;
    /** The share of the strongest wind from which it is seen, as in the shader of the fog. */
    private static final double FIRST = 0.05;
    /** The share from which it is seen whole: the heights where it blows stand out. */
    private static final double WHOLE = 0.5;
    // CHECKSTYLE OFF: MagicNumber (a table)
    /**
     * How each sky looks: the first values of {@link AirValue}, in this order. The clouds and the fog of the valley are
     * those of the weather.
     */
    private static final double[][] LOOKS =
    {
        {
            0, 0, 0, 0, 0.2, 0, 1
        },
        {
            0, 0.1, 0.1, 0, 0.32, 0.25, 0.85
        },
        {
            0, 0.35, 0.4, 0, 0.2, 0.9, 0.62
        },
        {
            0, 1, 0.75, 0, 0.2, 1, 0.45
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
    /** How long it has been shown, in seconds. */
    private double age;

    /**
     * Create the air, without weather.
     */
    Air()
    {
        super();
    }

    /**
     * Take the weather of the day. When the days pass too fast to be seen, one is shown for a while, then the one of
     * that moment.
     * 
     * @param today The weather.
     */
    void setWeather(Weather today)
    {
        final boolean first = weather == null;
        if (today.equals(weather) || !first && age < SHOWN)
        {
            return;
        }
        age = first ? SHOWN : 0;
        weather = today;
        final double[] look = LOOKS[today.sky().ordinal()];
        System.arraycopy(look, 0, targets, 0, look.length);
        set(AirValue.CLOUDS, today.sky().getClouds());
        set(AirValue.VALLEY, today.getFog());
        set(AirValue.FALL, today.sky().isWet() ? Maths.clamp(today.water() / HEAVY, LEAST_FALL, MOST_FALL) : 0);
        set(AirValue.SEA, today.sea());
        set(AirValue.GUSTS, today.gusts());
        if (first)
        {
            System.arraycopy(targets, 0, values, 0, COUNT);
        }
    }

    /**
     * Follow the next weather without waiting: the days can be seen again.
     */
    void hurry()
    {
        age = SHOWN;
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
        age += seconds;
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
     * Get how much of the wind is seen at an altitude: nothing in a breeze, all in a gale.
     * 
     * @param altitude The altitude, in meters.
     * @return The share, under 0 where the wind is not seen, over 1 in the strongest gales.
     */
    double getWind(double altitude)
    {
        return (Weather.getGusts(altitude, get(AirValue.GUSTS)) - BREEZE) / (GALE - BREEZE);
    }

    /**
     * Get how much of the wind is seen at an altitude.
     * 
     * @param altitude The altitude, in meters.
     * @return The share, from 0 to 1.
     */
    double seeWind(double altitude)
    {
        return Maths.smooth(FIRST, WHOLE, getWind(altitude));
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
