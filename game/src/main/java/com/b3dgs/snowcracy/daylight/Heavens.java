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
package com.b3dgs.snowcracy.daylight;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.terrain.Exposure;

/**
 * Where the sun, the moon and the stars are at a time of the year: the sun rises in the east and sets in the west,
 * lower in winter, and the moon goes from new to full in half a month.
 */
final class Heavens
{
    /** A whole turn. */
    private static final double CIRCLE = 2 * Math.PI;
    /** The days of a year. */
    private static final double YEAR = 365;
    /** The first day of the spring, from the start of the year. */
    private static final double SPRING = 78.5;
    /** The days from a new moon to the next one. */
    private static final double MONTH = 29.53;
    /** The age of the moon at the start of the first year, in months: the game starts with a young moon. */
    private static final double FIRST_AGE = 0.38;

    /** The sun. */
    private final Body star = new Body();
    /** The moon. */
    private final Body moon = new Body();
    /** How far the stars turned, in radians. */
    private double turn;
    /** The age of the moon, in months. */
    private double age;

    /**
     * Create the heavens.
     */
    Heavens()
    {
        super();
    }

    /**
     * Take a time.
     * 
     * @param days The days of the sun since the first midnight of the first year.
     * @param exposure The direction the main face looks at.
     */
    void set(double days, Exposure exposure)
    {
        final double longitude = CIRCLE * wrap((days - SPRING) / YEAR);
        age = wrap(FIRST_AGE + days / MONTH);
        final double hour = CIRCLE * (wrap(days) - 0.5);
        star.set(longitude, hour, exposure);
        final double ascension = Body.getAscension(longitude);
        final double ahead = longitude + CIRCLE * age;
        moon.set(ahead, hour + ascension - Body.getAscension(ahead), exposure);
        turn = hour + ascension;
    }

    /**
     * Get the sun.
     * 
     * @return The sun, always the same object.
     */
    Body getSun()
    {
        return star;
    }

    /**
     * Get the moon.
     * 
     * @return The moon, always the same object.
     */
    Body getMoon()
    {
        return moon;
    }

    /**
     * Get the share of the moon that is lit.
     * 
     * @return The share, 0 for a new moon and 1 for a full one.
     */
    double getMoonlight()
    {
        return (1 - Maths.cos(CIRCLE * age)) / 2;
    }

    /**
     * Get how far the stars turned.
     * 
     * @return The angle to the west, in radians.
     */
    double getTurn()
    {
        return turn;
    }

    /**
     * Get what is left after the whole turns.
     * 
     * @param value The turns.
     * @return The rest, from 0 to 1.
     */
    private static double wrap(double value)
    {
        return value - Math.floor(value);
    }
}
