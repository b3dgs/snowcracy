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

import java.util.List;

/**
 * The lifts and runs of a mountain made by hand, in the order they were built, and its summits.
 * 
 * @param key The key of the name of the resort, which the ones of its summits start with.
 * @param stations The stations, the first one in the town.
 * @param lifts The lifts.
 * @param runs The runs.
 * @param routes The most ski routes, marked where the ground is good for them.
 * @param trails The most cross-country ski trails, laid in the same way.
 * @param summits The place of each summit that has a name.
 */
record Design(String key,
              List<Place> stations,
              List<LiftLink> lifts,
              List<RunLink> runs,
              int routes,
              int trails,
              List<Place> summits)
{
    /**
     * A lift.
     * 
     * @param bottom The index of its bottom station.
     * @param top The index of its top station.
     * @param type Its type.
     */
    record LiftLink(int bottom, int top, LiftType type)
    {
        // Values only.
    }

    /**
     * A run.
     * 
     * @param top The index of the station where it starts.
     * @param bottom The index of the station where it ends.
     * @param level Its level.
     */
    record RunLink(int top, int bottom, RunLevel level)
    {
        // Values only.
    }
}
