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
 * Finds what a resort was while it grew from its town: the first lifts, each one with a way down, the runs that go
 * with them, and the same share of the cross-country ski trails. Lifts that only have a way down together open
 * together.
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
     * @param share The share of the lifts, from 0 to 1, never passed, except by the first lifts: some are always kept.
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
            grown = grow(lifts, lifts.isEmpty() ? count : wished - lifts.cardinality());
        }
        final BitSet runs = findRuns(lifts, true);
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
        Resort part = builder.build();
        for (int i = whole.trails().size() - 1; i >= Math.round(whole.trails().size() * share); i--)
        {
            part = part.withoutTrail(i);
        }
        return part;
    }

    /**
     * Add the smallest group of lifts that are reached and have a way down together: one lift most of the time.
     * 
     * @param lifts The lifts kept, changed.
     * @param most The most lifts to add.
     * @return <code>false</code> if there is no such group.
     */
    private boolean grow(BitSet lifts, int most)
    {
        boolean grown = false;
        for (int size = 1; size <= most && !grown; size++)
        {
            grown = addGroup(lifts, 0, size);
        }
        return grown;
    }

    /**
     * Add the first group of lifts of a size that are reached and have a way down.
     * 
     * @param lifts The lifts kept, changed if there is one.
     * @param from The index of the first lift that may be added.
     * @param size The count of lifts to add.
     * @return <code>false</code> if there is none.
     */
    private boolean addGroup(BitSet lifts, int from, int size)
    {
        boolean added = size == 0 && isLinked(lifts);
        if (size > 0)
        {
            final int count = whole.lifts().size();
            for (int i = lifts.nextClearBit(from); i < count && !added; i = lifts.nextClearBit(i + 1))
            {
                lifts.set(i);
                added = addGroup(lifts, i + 1, size - 1);
                lifts.set(i, added);
            }
        }
        return added;
    }

    /**
     * Check that skiers can use some lifts and come back.
     * 
     * @param lifts The lifts.
     * @return <code>true</code> if they can use all of them.
     */
    private boolean isLinked(BitSet lifts)
    {
        final BitSet runs = findRuns(lifts, false);
        final Access access = new Access(whole, lifts::get, runs::get, false, -1);
        return lifts.stream().allMatch(lift -> access.getLift(lift) == Link.LINKED);
    }

    /**
     * Find the runs that go with some lifts.
     * 
     * @param lifts The lifts.
     * @param routes Whether the ski routes are among them: none is the only way down of a lift.
     * @return The runs that are linked both ways without any other lift or run.
     */
    private BitSet findRuns(BitSet lifts, boolean routes)
    {
        final BitSet runs = new BitSet();
        for (int i = 0; i < whole.runs().size(); i++)
        {
            runs.set(i, routes || !whole.runs().get(i).grade().isRoute());
        }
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
