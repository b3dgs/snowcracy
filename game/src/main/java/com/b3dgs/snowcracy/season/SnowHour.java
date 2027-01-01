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
package com.b3dgs.snowcracy.season;

import com.b3dgs.snowcracy.calendar.DayHours;

/**
 * The hour whose snow is shown.
 */
public final class SnowHour
{
    /**
     * Get the hour whose snow is shown.
     * 
     * @param season The days.
     * @return The current hour, or the one the lifts close at while the days fly by, without an hour.
     */
    public static int of(Season season)
    {
        return season.isFlying() ? season.getSnowDay().getClosing() : DayHours.getHour(season.getTime());
    }

    /**
     * Private constructor.
     */
    private SnowHour()
    {
        super();
    }
}
