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

import java.util.BitSet;

import com.b3dgs.snowcracy.resort.Access.Link;

/**
 * Finds what a resort was while it grew from its town: the first lifts, each one with a way down, and the runs that go
 * with them.
 */
final class Growth
{
    /** The whole resort. */
    private final Resort whole;

    /**
     * Create the growth of a resort.
     * 
     * @param whole The whole resort.
     */
    Growth(Resort whole)
    {
        super();
        this.whole = whole;
    }

    /**
     * Keep a part of the resort. Everything kept is linked with the town both ways.
     * 
     * @param share The share of the lifts, from 0 to 1: one of them at least.
     * @return The resort.
     */
    Resort cut(double share)
    {
        final int count = whole.lifts().size();
        final int wished = Math.max(1, (int) Math.round(count * share));
        if (wished >= count)
        {
            return whole;
        }
        final BitSet lifts = new BitSet(count);
        boolean grown = true;
        while (grown && lifts.cardinality() < wished)
        {
            grown = grow(lifts);
        }
        final BitSet runs = findRuns(lifts);
        final ResortBuilder builder = new ResortBuilder(whole);
        for (int i = whole.runs().size() - 1; i >= 0; i--)
        {
            if (!runs.get(i))
            {
                builder.removeRun(i);
            }
        }
        for (int i = count - 1; i >= 0; i--)
        {
            if (!lifts.get(i))
            {
                builder.removeLift(i);
            }
        }
        return builder.build();
    }

    /**
     * Add the first lift that is reached and has a way down.
     * 
     * @param lifts The lifts kept, changed.
     * @return <code>false</code> if there is none.
     */
    private boolean grow(BitSet lifts)
    {
        for (int i = lifts.nextClearBit(0); i < whole.lifts().size(); i = lifts.nextClearBit(i + 1))
        {
            lifts.set(i);
            if (isLinked(lifts))
            {
                return true;
            }
            lifts.clear(i);
        }
        return false;
    }

    /**
     * Check that skiers can use some lifts and come back.
     * 
     * @param lifts The lifts.
     * @return <code>true</code> if they can use all of them.
     */
    private boolean isLinked(BitSet lifts)
    {
        final BitSet runs = findRuns(lifts);
        final Access access = new Access(whole, lifts::get, runs::get, false, -1);
        return lifts.stream().allMatch(lift -> access.getLift(lift) == Link.LINKED);
    }

    /**
     * Find the runs that go with some lifts.
     * 
     * @param lifts The lifts.
     * @return The runs that are linked both ways without any other lift or run.
     */
    private BitSet findRuns(BitSet lifts)
    {
        final BitSet runs = new BitSet();
        runs.set(0, whole.runs().size());
        int before;
        do
        {
            before = runs.cardinality();
            final Access access = new Access(whole, lifts::get, runs::get, false, -1);
            for (int i = runs.nextSetBit(0); i >= 0; i = runs.nextSetBit(i + 1))
            {
                if (access.getRun(i) != Link.LINKED)
                {
                    runs.clear(i);
                }
            }
        }
        while (runs.cardinality() < before);
        return runs;
    }
}
