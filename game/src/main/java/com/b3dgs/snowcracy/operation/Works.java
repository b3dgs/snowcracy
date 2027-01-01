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
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;

import com.b3dgs.snowcracy.resort.Cable;
import com.b3dgs.snowcracy.resort.CannonLine;
import com.b3dgs.snowcracy.resort.CannonMode;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.NordicTrail;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * Knows what is built among what the player planned. A lift is known by its two stations, a run by its line, snow
 * cannons by their model and their place: another name, level or mode does not make another one. But a run made a ski
 * route, or the opposite, is one more work.
 */
public final class Works
{
    /** The name of the lifts in a saved game. */
    private static final String LIFTS_KEY = "lifts";
    /** The name of the runs in a saved game. */
    private static final String RUNS_KEY = "runs";
    /** The name of the snow cannons in a saved game. */
    private static final String CANNONS_KEY = "cannons";
    /** The name of the cross-country ski trails in a saved game. */
    private static final String TRAILS_KEY = "trails";

    /** The lifts built. */
    private final Set<Cable> lifts = new HashSet<>();
    /** The lines of the runs built, and whether each one is a ski route. */
    private final Map<Path, Boolean> runs = new IdentityHashMap<>();
    /** The snow cannons built, all in the same mode. */
    private final Set<CannonLine> cannons = new HashSet<>();
    /** The lines of the cross-country ski trails built. */
    private final Set<Path> trails = Collections.newSetFromMap(new IdentityHashMap<>());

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
        clear();
        resort.lifts().forEach(lift -> lifts.add(Cable.of(resort, lift)));
        resort.runs().forEach(this::build);
        resort.cannons().forEach(line -> cannons.add(line.with(CannonMode.AUTOMATIC)));
        resort.trails().forEach(trail -> trails.add(trail.path()));
    }

    /**
     * Write what is built for a saved game, by its place in the resort.
     * 
     * @param resort The resort.
     * @param file Where to write.
     */
    public void write(Resort resort, StateWriter file)
    {
        file.put(LIFTS_KEY, find(resort.lifts().size(), i -> isBuilt(resort, resort.lifts().get(i))));
        file.put(RUNS_KEY, find(resort.runs().size(), i -> isBuilt(resort.runs().get(i))));
        file.put(CANNONS_KEY, find(resort.cannons().size(), i -> isBuilt(resort.cannons().get(i))));
        file.put(TRAILS_KEY, find(resort.trails().size(), i -> isBuilt(resort.trails().get(i))));
    }

    /**
     * Read what is built again from a saved game.
     * 
     * @param resort The resort, read before.
     * @param file What was written.
     * @throws IndexOutOfBoundsException If it does not fit.
     */
    public void read(Resort resort, StateReader file)
    {
        clear();
        for (final int index : file.getInts(LIFTS_KEY))
        {
            lifts.add(Cable.of(resort, resort.lifts().get(index)));
        }
        for (final int index : file.getInts(RUNS_KEY))
        {
            build(resort.runs().get(index));
        }
        for (final int index : file.getInts(CANNONS_KEY))
        {
            cannons.add(resort.cannons().get(index).with(CannonMode.AUTOMATIC));
        }
        for (final int index : file.getInts(TRAILS_KEY))
        {
            trails.add(resort.trails().get(index).path());
        }
    }

    /**
     * Find what is built.
     * 
     * @param count The count of what is planned.
     * @param built Tells what is built.
     * @return The places of what is built.
     */
    private static int[] find(int count, IntPredicate built)
    {
        return IntStream.range(0, count).filter(built).toArray();
    }

    /**
     * Build a run.
     * 
     * @param run The run.
     */
    private void build(Run run)
    {
        runs.put(run.path(), Boolean.valueOf(run.grade().isRoute()));
    }

    /**
     * Forget what is built.
     */
    private void clear()
    {
        lifts.clear();
        runs.clear();
        cannons.clear();
        trails.clear();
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
        return Boolean.valueOf(run.grade().isRoute()).equals(runs.get(run.path()));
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
     * Tell whether a cross-country ski trail is built.
     * 
     * @param trail The trail.
     * @return <code>true</code> if it is.
     */
    public boolean isBuilt(NordicTrail trail)
    {
        return trails.contains(trail.path());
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
}
