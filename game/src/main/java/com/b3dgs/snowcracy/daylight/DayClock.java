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

import com.b3dgs.snowcracy.calendar.DayHours;

/**
 * The hour the sky shows, the one of {@link DayHours}. When the days fly by, faster than the eye can follow, the sky
 * stands still and the light goes to the middle of the day, so that the map never blinks.
 */
final class DayClock
{
    /** How fast the light goes to the middle of the day and comes back, in shares of what is left per second. */
    private static final double SPEED = 5;
    /** The least change of the light. */
    private static final double LEAST = 0.001;

    /** The day of the game and what is passed of it, shown by the sky. */
    private double shown;
    /** How much of the hour is shown, from 0 to 1. */
    private double depth = 1;

    /**
     * Create the clock.
     */
    DayClock()
    {
        super();
    }

    /**
     * Show a time at once.
     * 
     * @param days The days since the first one, with what is passed of this one.
     */
    void set(double days)
    {
        shown = days;
        depth = 1;
    }

    /**
     * Follow the days.
     * 
     * @param seconds The duration of the step, in seconds.
     * @param days The days since the first one, with what is passed of this one.
     * @param flying Whether the days fly by.
     */
    void update(double seconds, double days, boolean flying)
    {
        final double wanted = flying ? 0 : 1;
        depth += (wanted - depth) * Math.min(1, SPEED * seconds);
        if (Math.abs(wanted - depth) < LEAST)
        {
            depth = wanted;
        }
        if (!flying)
        {
            shown = days;
        }
    }

    /**
     * Get the time shown.
     * 
     * @return The days of the sun since the first midnight.
     */
    double getTime()
    {
        return DayHours.getTime(shown);
    }

    /**
     * Get how much of the hour is shown, against the middle of the day.
     * 
     * @return The share, from 0 to 1.
     */
    double getDepth()
    {
        return depth;
    }
}
