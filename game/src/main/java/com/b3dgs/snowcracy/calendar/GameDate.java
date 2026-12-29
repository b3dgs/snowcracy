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

import java.util.regex.Pattern;

import com.b3dgs.lionengine.Checks;

/**
 * A day of the game. Every year has 365 days, and the first day of the first year is a Monday.
 * 
 * @param number The days since the first of January of the first year.
 */
public record GameDate(int number)
{
    /** The days of a year. */
    public static final int YEAR = 365;
    /** The days of a week. */
    public static final int WEEK = 7;
    /** The weekday of a Saturday. */
    public static final int SATURDAY = 5;
    /** The weekday of a Sunday. */
    public static final int SUNDAY = 6;
    /** How a date is written. */
    private static final Pattern WRITTEN = Pattern.compile("\\d\\d-\\d\\d");
    // CHECKSTYLE OFF: MagicNumber (the table of the months)
    /** The first day of each month, then the end of the year. */
    private static final int[] MONTHS =
    {
        0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334, YEAR
    };
    // CHECKSTYLE ON: MagicNumber

    /**
     * Create a day.
     * 
     * @throws IllegalArgumentException If it is before the first year.
     */
    public GameDate
    {
        Checks.notNegative(number, "Day");
    }

    /**
     * Get the day of the year of a date written as in <code>12-25</code>.
     * 
     * @param text The month and the day, with two digits each.
     * @return The day of the year, from 0, or -1 if there is no such date.
     */
    static int parse(String text)
    {
        if (!WRITTEN.matcher(text).matches())
        {
            return -1;
        }
        final int dash = text.indexOf('-');
        final int month = Integer.parseInt(text.substring(0, dash)) - 1;
        final int day = Integer.parseInt(text.substring(dash + 1)) - 1;
        final boolean valid = month >= 0 && month < MONTHS.length - 1 && day >= 0
                              && day < MONTHS[month + 1] - MONTHS[month];
        return valid ? MONTHS[month] + day : -1;
    }

    /**
     * Get the day after some others.
     * 
     * @param days The number of days.
     * @return The day.
     */
    public GameDate plus(int days)
    {
        return new GameDate(number + days);
    }

    /**
     * Get the year.
     * 
     * @return The year, from 1.
     */
    public int getYear()
    {
        return number / YEAR + 1;
    }

    /**
     * Get the day of the year.
     * 
     * @return The day, from 0.
     */
    public int getDayOfYear()
    {
        return number % YEAR;
    }

    /**
     * Get the month.
     * 
     * @return The month, from 1 to 12.
     */
    public int getMonth()
    {
        int month = 1;
        while (getDayOfYear() >= MONTHS[month])
        {
            month++;
        }
        return month;
    }

    /**
     * Get the day of the month.
     * 
     * @return The day, from 1.
     */
    public int getDay()
    {
        return getDayOfYear() - MONTHS[getMonth() - 1] + 1;
    }

    /**
     * Get the day of the week.
     * 
     * @return The day, from 0 for Monday to 6 for Sunday.
     */
    public int getWeekday()
    {
        return number % WEEK;
    }
}
