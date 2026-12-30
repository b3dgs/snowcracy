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
package com.b3dgs.snowcracy.operation;

import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Station;

/**
 * A lift by its place and its kind: the one of the resort may be another object after a change of the plan.
 * 
 * @param from Its bottom station.
 * @param middle Its turn or its mid station, <code>null</code> if it has none.
 * @param to Its top station.
 * @param type Its kind.
 */
record Cable(Station from, Station middle, Station to, LiftType type)
{
    /**
     * Get the place of a lift.
     * 
     * @param resort Its resort.
     * @param lift The lift.
     * @return The place.
     */
    static Cable of(Resort resort, Lift lift)
    {
        return new Cable(resort.stations().get(lift.from()),
                         lift.middle(),
                         resort.stations().get(lift.to()),
                         lift.type());
    }
}
