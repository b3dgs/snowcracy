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

import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Set;

import com.b3dgs.snowcracy.resort.CannonLine;
import com.b3dgs.snowcracy.resort.CannonMode;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.resort.Station;

/**
 * Knows what is built among what the player planned. A lift is known by its two stations, a run by its line, snow
 * cannons by their model and their place: another name, level or mode does not make another one.
 */
public final class Works
{
    /** The lifts built. */
    private final Set<Cable> lifts = new HashSet<>();
    /** The lines of the runs built. */
    private final Set<Path> runs = Collections.newSetFromMap(new IdentityHashMap<>());
    /** The snow cannons built, all in the same mode. */
    private final Set<CannonLine> cannons = new HashSet<>();

    /**
     * Create the works, with nothing built.
     */
    public Works()
    {
        super();
    }

    /**
     * Build all that is planned, and take away what is not in the plan any more.
     * 
     * @param resort The plan.
     */
    public void build(Resort resort)
    {
        lifts.clear();
        runs.clear();
        cannons.clear();
        resort.lifts().forEach(lift -> lifts.add(Cable.of(resort, lift)));
        resort.runs().forEach(run -> runs.add(run.path()));
        resort.cannons().forEach(line -> cannons.add(line.with(CannonMode.AUTOMATIC)));
    }

    /**
     * Tell whether a lift is built.
     * 
     * @param resort Its resort.
     * @param lift The lift.
     * @return <code>true</code> if it is.
     */
    public boolean isBuilt(Resort resort, Lift lift)
    {
        return lifts.contains(Cable.of(resort, lift));
    }

    /**
     * Tell whether a run is built.
     * 
     * @param run The run.
     * @return <code>true</code> if it is.
     */
    public boolean isBuilt(Run run)
    {
        return runs.contains(run.path());
    }

    /**
     * Tell whether snow cannons are built.
     * 
     * @param line The cannons.
     * @return <code>true</code> if they are.
     */
    public boolean isBuilt(CannonLine line)
    {
        return cannons.contains(line.with(CannonMode.AUTOMATIC));
    }

    /**
     * Tell whether nothing is built.
     * 
     * @return <code>true</code> if there is no lift and no run.
     */
    public boolean isEmpty()
    {
        return lifts.isEmpty() && runs.isEmpty();
    }

    /**
     * A lift that is built, by its place and its kind.
     * 
     * @param from Its bottom station.
     * @param middle Its turn or its mid station, <code>null</code> if it has none.
     * @param to Its top station.
     * @param type Its kind.
     */
    private record Cable(Station from, Station middle, Station to, LiftType type)
    {
        /**
         * Get the place of a lift.
         * 
         * @param resort Its resort.
         * @param lift The lift.
         * @return The place.
         */
        private static Cable of(Resort resort, Lift lift)
        {
            return new Cable(resort.stations().get(lift.from()),
                             lift.middle(),
                             resort.stations().get(lift.to()),
                             lift.type());
        }
    }
}
