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
package com.b3dgs.snowcracy.staff;

import com.b3dgs.snowcracy.resort.LiftType;

/**
 * The people at work on a day.
 * 
 * @param rules What each lift and each run needs.
 * @param crew The people for the lifts.
 * @param reach The runs the drivers can groom in a night, in kilometers.
 */
public record Team(StaffRules rules, int crew, double reach)
{
    /** Nobody is ever missing. */
    public static final Team WHOLE = new Team(null, Integer.MAX_VALUE, Double.MAX_VALUE);

    /**
     * Get the people a lift needs to run.
     * 
     * @param type Its type.
     * @return The count.
     */
    public int getCrew(LiftType type)
    {
        return rules == null ? 0 : rules.getCrew(type);
    }
}
