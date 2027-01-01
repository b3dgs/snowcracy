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

/**
 * The level of a run, by its steepest part, with the colors of the French pistes, or the one of a ski route:
 * a way down that is marked, and neither groomed nor patrolled.
 */
public enum Grade
{
    // CHECKSTYLE OFF: MagicNumber (the table of the grades)
    /** For beginners. */
    GREEN("grade.green", 15, 0xFF2E9E48),
    /** Easy. */
    BLUE("grade.blue", 25, 0xFF1E78D2),
    /** Difficult. */
    RED("grade.red", 40, 0xFFE0262E),
    /** For experts. */
    BLACK("grade.black", Double.MAX_VALUE, 0xFF161616),
    /** A ski route, for good skiers whatever its slope. */
    ROUTE("grade.route", Double.MAX_VALUE, 0xFFFFD21E);
    // CHECKSTYLE ON: MagicNumber

    /** The key of its text. */
    private final String key;
    /** The steepest slope of its runs, in percent. */
    private final double steepest;
    /** Its color. */
    private final int color;

    /**
     * Create the grade.
     * 
     * @param key The key of its text.
     * @param steepest The steepest slope of its runs, in percent.
     * @param color Its color, opaque.
     */
    Grade(String key, double steepest, int color)
    {
        this.key = key;
        this.steepest = steepest;
        this.color = color;
    }

    /**
     * Get the grade of a slope.
     * 
     * @param slope The slope of the steepest part of a run, in percent.
     * @return The easiest grade that accepts it, never {@link #ROUTE}.
     */
    public static Grade of(double slope)
    {
        Grade grade = GREEN;
        while (slope > grade.steepest)
        {
            grade = values()[grade.ordinal() + 1];
        }
        return grade;
    }

    /**
     * Tell whether it is the one of a ski route.
     * 
     * @return <code>true</code> for a way down that is marked, and neither groomed nor patrolled.
     */
    public boolean isRoute()
    {
        return this == ROUTE;
    }

    /**
     * Get the key of its text.
     * 
     * @return The key in the strings files.
     */
    public String getKey()
    {
        return key;
    }

    /**
     * Get the steepest slope of its runs.
     * 
     * @return The slope, in percent.
     */
    public double getSteepest()
    {
        return steepest;
    }

    /**
     * Get its color on the map.
     * 
     * @return The color, opaque.
     */
    public int getColor()
    {
        return color;
    }
}
