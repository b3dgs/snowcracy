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
package com.b3dgs.snowcracy.calendar;

/**
 * The hours of a day of the game. It goes from nine in the morning to the next one, and its hours all last
 * as long, by day and by night.
 */
public final class DayHours
{
    /** The hour a day of the game starts, when the lifts open. */
    public static final int OPENING = 9;
    /** The hours of a day. */
    public static final int HOURS = 24;
    /** The minutes of an hour. */
    public static final int MINUTES = 60;
    /** Less than a second, in days: a round hour is not told a minute before. */
    private static final double ROUNDING = 1e-6;

    /**
     * Get the time of the clock.
     * 
     * @param days The days of the game since the first one, with what is passed of this one.
     * @return The days since the first midnight.
     */
    public static double getTime(double days)
    {
        return days + (double) OPENING / HOURS;
    }

    /**
     * Get when an hour comes in a day of the game.
     * 
     * @param hour The hour since the midnight before its morning, from {@link #OPENING}.
     * @return What is passed of the day, from 0 to 1.
     */
    public static double getPassed(double hour)
    {
        return Math.clamp((hour - OPENING) / HOURS, 0.0, 1.0);
    }

    /**
     * Get the minute the clock shows.
     * 
     * @param days The days of the game since the first one, with what is passed of this one.
     * @return The minutes since midnight.
     */
    public static int getMinute(double days)
    {
        final double time = getTime(days) + ROUNDING;
        return (int) ((time - Math.floor(time)) * HOURS * MINUTES);
    }

    /**
     * Get the hour of a day of the game.
     * 
     * @param days The days of the game since the first one, with what is passed of this one.
     * @return The hour since the midnight before its morning, from {@link #OPENING}, over 24 after the next midnight.
     */
    public static int getHour(double days)
    {
        return (int) ((getTime(days) + ROUNDING - Math.floor(days)) * HOURS);
    }

    /**
     * Private constructor.
     */
    private DayHours()
    {
        throw new UnsupportedOperationException();
    }
}
