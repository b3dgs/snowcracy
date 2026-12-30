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

import com.b3dgs.snowcracy.calendar.DayHours;
import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.terrain.Exposure;

/**
 * The sun on a slope by the hour: on the east in the morning, on the south at noon, on the west in the afternoon, and
 * nearly never on the north before the spring.
 */
final class Sunshine
{
    /** A whole turn. */
    private static final double CIRCLE = 2 * Math.PI;
    /** The first day of the spring, from the start of the year. */
    private static final double SPRING = 78.5;
    /** The hour the sun is in the south. */
    private static final double SOUTH = DayHours.HOURS / 2.0;
    /** Cosine of the latitude of the area, about the one of the Alps: 45.5 degrees north. */
    private static final double LATITUDE_COS = Maths.cos(Math.toRadians(45.5));
    /** Sine of the latitude of the area. */
    private static final double LATITUDE_SIN = Maths.sin(Math.toRadians(45.5));
    /** Sine of the lean of the axis of the Earth: 23.44 degrees. */
    private static final double LEAN_SIN = Maths.sin(Math.toRadians(23.44));
    /** Cosine of the slope of a usual run: 20 degrees. */
    private static final double SLOPE_COS = Maths.cos(Math.toRadians(20));
    /** Sine of the slope of a usual run. */
    private static final double SLOPE_SIN = Maths.sin(Math.toRadians(20));

    /**
     * Get the light a slope receives under a clear sky.
     * 
     * @param date The day.
     * @param hour The hour since midnight.
     * @param exposure The direction the slope looks at.
     * @return The light, from 0 in the shade to 1 when the slope faces the sun.
     */
    static double getLight(GameDate date, double hour, Exposure exposure)
    {
        final double high = LEAN_SIN * Maths.sin(CIRCLE * (date.getDayOfYear() - SPRING) / GameDate.YEAR);
        final double side = Math.sqrt(1 - high * high);
        final double turn = CIRCLE * (hour - SOUTH) / DayHours.HOURS;
        final double up = high * LATITUDE_SIN + side * LATITUDE_COS * Maths.cos(turn);
        if (up <= 0)
        {
            return 0;
        }
        final double east = -side * Maths.sin(turn);
        final double north = high * LATITUDE_COS - side * LATITUDE_SIN * Maths.cos(turn);
        final double ahead = switch (exposure)
        {
            case NORTH -> north;
            case EAST -> east;
            case SOUTH -> -north;
            case WEST -> -east;
        };
        return Math.max(0, up * SLOPE_COS + ahead * SLOPE_SIN);
    }

    /**
     * Private constructor.
     */
    private Sunshine()
    {
        throw new UnsupportedOperationException();
    }
}
