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

package com.b3dgs.snowcracy.avalancheview;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.avalanche.DangerLevel;
import com.b3dgs.snowcracy.calendar.DayHours;

/**
 * When the avalanches of a day come down: always at the same minutes of the same day, so that nothing is to be saved.
 */
final class SlideHours
{
    /** The most avalanches of a day. */
    static final int MOST = 8;
    /** The first minute of the clock: the lifts are open and there is light. */
    static final int FIRST = DayHours.OPENING * DayHours.MINUTES + 10;
    /** The last minute, before the light goes. */
    static final int LAST = 16 * DayHours.MINUTES + 30;
    /** How many come down in a day on average, at each level of danger. */
    private static final double[] COUNTS =
    {
        0, 0.3, 1.7, 4, 7
    };

    /** The minutes of the clock. */
    private final int[] minutes = new int[MOST];
    /** How many there are. */
    private int count;

    /**
     * Create the hours of a day without any avalanche.
     */
    SlideHours()
    {
        super();
    }

    /**
     * Draw the hours of a day.
     * 
     * @param random The random numbers of the day.
     * @param level The danger of the day.
     */
    void draw(RandomSource random, DangerLevel level)
    {
        count = (int) (COUNTS[level.ordinal()] + random.nextDouble());
        for (int i = 0; i < count; i++)
        {
            minutes[i] = random.nextInt(FIRST, LAST);
        }
    }

    /**
     * Get the number of avalanches of the day.
     * 
     * @return The count.
     */
    int getCount()
    {
        return count;
    }

    /**
     * Count those that start between two minutes of the day.
     * 
     * @param before The first minute, already passed.
     * @param now The last minute, just reached.
     * @return The count, 0 over midnight.
     */
    int count(int before, int now)
    {
        int started = 0;
        for (int i = 0; i < count; i++)
        {
            if (minutes[i] > before && minutes[i] <= now)
            {
                started++;
            }
        }
        return started;
    }
}
