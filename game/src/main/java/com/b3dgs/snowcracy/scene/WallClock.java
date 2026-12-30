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
package com.b3dgs.snowcracy.scene;

import java.util.Calendar;
import java.util.function.IntSupplier;

import com.b3dgs.snowcracy.calendar.DayHours;

/**
 * The clock of the player, to see the real time go by. It is only shown: nothing in the game depends on it.
 */
final class WallClock
{
    /** The time between two looks at the clock of the system, in seconds. */
    private static final double PERIOD = 1;

    /** Gives the minutes since midnight. */
    private final IntSupplier source;
    /** The minutes since midnight at the last look. */
    private int minute;
    /** The time before the next look, in seconds. */
    private double left;

    /**
     * Create the clock of the system.
     */
    WallClock()
    {
        this(WallClock::read);
    }

    /**
     * Create a clock.
     * 
     * @param source Gives the minutes since midnight.
     */
    WallClock(IntSupplier source)
    {
        super();
        this.source = source;
        minute = source.getAsInt();
        left = PERIOD;
    }

    /**
     * Read the clock of the system, where the player lives.
     * 
     * @return The minutes since midnight.
     */
    private static int read()
    {
        // The package java.time is missing on iOS.
        final Calendar now = Calendar.getInstance();
        return now.get(Calendar.HOUR_OF_DAY) * DayHours.MINUTES + now.get(Calendar.MINUTE);
    }

    /**
     * Look at the clock from time to time.
     * 
     * @param seconds The duration of the step, in seconds.
     */
    void update(double seconds)
    {
        left -= seconds;
        if (left <= 0)
        {
            left = PERIOD;
            minute = source.getAsInt();
        }
    }

    /**
     * Get the time.
     * 
     * @return The minutes since midnight.
     */
    int getMinute()
    {
        return minute;
    }
}
