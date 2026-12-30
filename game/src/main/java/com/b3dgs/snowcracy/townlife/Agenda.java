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
package com.b3dgs.snowcracy.townlife;

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * How lively the town is at each hour, from 0 for nobody to 1.
 */
public final class Agenda
{
    // CHECKSTYLE OFF: MagicNumber (the values of each hour, from midnight to midnight, side by side)
    /** Who walks in the streets, every two hours: they never are quite empty. */
    private static final double[] WALKING =
    {
        0.12, 0.06, 0.05, 0.12, 0.75, 0.8, 0.65, 0.65, 1, 0.95, 0.7, 0.4, 0.12
    };
    /** The traffic, every two hours. */
    private static final double[] DRIVING =
    {
        0.15, 0.08, 0.08, 0.35, 0.95, 0.8, 0.6, 0.7, 1, 0.85, 0.5, 0.3, 0.15
    };
    /** Who sits or stands outside, every two hours. */
    private static final double[] RESTING =
    {
        0.05, 0, 0, 0, 0.45, 0.75, 1, 1, 0.9, 0.75, 0.6, 0.35, 0.05
    };
    /** Who is at home with the lights on, every two hours. */
    private static final double[] AWAKE =
    {
        0.25, 0.08, 0.06, 0.55, 1, 1, 1, 1, 1, 1, 1, 0.75, 0.25
    };
    /** The hour the ice rink and the pool open. */
    private static final double OPENING = 9.5;
    /** The hour they close. */
    private static final double CLOSING = 22;
    // CHECKSTYLE ON: MagicNumber
    /** The hours between two values. */
    private static final double STEP = 2;
    /** The part of the people who go out under the rain or the snow. */
    private static final double WET = 0.6;
    /** The part of them who go out in a storm. */
    private static final double STORM = 0.3;

    /**
     * Get who walks in the streets.
     * 
     * @param moment The moment.
     * @return From 0 to 1.
     */
    static double getWalking(Moment moment)
    {
        return get(WALKING, moment.getHour()) * getWeather(moment);
    }

    /**
     * Get the traffic.
     * 
     * @param moment The moment.
     * @return From 0 to 1.
     */
    static double getDriving(Moment moment)
    {
        return get(DRIVING, moment.getHour()) * (moment.isStorm() ? WET : 1);
    }

    /**
     * Get who sits or stands outside.
     * 
     * @param moment The moment.
     * @return From 0 to 1.
     */
    public static double getResting(Moment moment)
    {
        return get(RESTING, moment.getHour()) * getWeather(moment);
    }

    /**
     * Get who is at home and awake.
     * 
     * @param moment The moment.
     * @return From 0 to 1.
     */
    public static double getAwake(Moment moment)
    {
        return get(AWAKE, moment.getHour());
    }

    /**
     * Tell whether the ice rink and the pool are open.
     * 
     * @param moment The moment.
     * @return <code>true</code> if they are.
     */
    public static boolean isOpen(Moment moment)
    {
        return moment.getHour() >= OPENING && moment.getHour() < CLOSING && !moment.isStorm();
    }

    /**
     * Get who goes out by this weather.
     * 
     * @param moment The moment.
     * @return From 0 to 1.
     */
    private static double getWeather(Moment moment)
    {
        final double out = moment.isRain() || moment.isSnowfall() ? WET : 1;
        return moment.isStorm() ? STORM : out;
    }

    /**
     * Read a table.
     * 
     * @param values The values.
     * @param hour The hour, from 0 to 24.
     * @return The value.
     */
    private static double get(double[] values, double hour)
    {
        final double place = hour / STEP;
        final int before = Math.min((int) place, values.length - 2);
        return Maths.mix(values[before], values[before + 1], place - before);
    }

    /**
     * Private constructor.
     */
    private Agenda()
    {
        throw new UnsupportedOperationException();
    }
}
