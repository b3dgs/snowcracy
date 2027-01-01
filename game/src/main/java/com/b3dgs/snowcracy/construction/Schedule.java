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
package com.b3dgs.snowcracy.construction;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The works in progress of one kind. They start in the works season only, all side by side, and those that are started
 * go on until they are finished.
 * 
 * @param <K> What is built.
 */
public final class Schedule<K>
{
    /** The days of work done on what is started. */
    private final Map<K, Integer> works = new HashMap<>();

    /**
     * Create without works.
     */
    public Schedule()
    {
        super();
    }

    /**
     * Work for a day.
     * 
     * @param needed The days each thing that is not built yet needs. The works of anything else are given up.
     * @param open Whether new works can start.
     * @return What is finished.
     */
    public Set<K> pass(Map<K, Integer> needed, boolean open)
    {
        works.keySet().retainAll(needed.keySet());
        final Set<K> finished = new HashSet<>();
        needed.forEach((work, days) ->
        {
            if (open || isStarted(work))
            {
                final int done = getDone(work) + 1;
                works.put(work, Integer.valueOf(done));
                if (done >= days.intValue())
                {
                    finished.add(work);
                }
            }
        });
        works.keySet().removeAll(finished);
        return finished;
    }

    /**
     * Forget the works.
     */
    public void clear()
    {
        works.clear();
    }

    /**
     * Set the days of work done, from a saved game.
     * 
     * @param work What is built.
     * @param done The days, 0 if the works are not started.
     */
    public void set(K work, int done)
    {
        if (done > 0)
        {
            works.put(work, Integer.valueOf(done));
        }
    }

    /**
     * Get the days of work done.
     * 
     * @param work What is built.
     * @return The days, 0 if the works are not started.
     */
    public int getDone(K work)
    {
        final Integer done = works.get(work);
        return done == null ? 0 : done.intValue();
    }

    /**
     * Tell whether the works of something are started.
     * 
     * @param work What is built.
     * @return <code>true</code> if they are.
     */
    public boolean isStarted(K work)
    {
        return works.containsKey(work);
    }

    /**
     * Tell whether there is no work in progress.
     * 
     * @return <code>true</code> if nothing is started.
     */
    public boolean isEmpty()
    {
        return works.isEmpty();
    }
}
