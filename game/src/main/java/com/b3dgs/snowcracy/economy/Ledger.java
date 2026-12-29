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
package com.b3dgs.snowcracy.economy;

/**
 * The money that came and went in a season: from the end of a winter to the end of the next one.
 */
public final class Ledger
{
    /** The entries. */
    private static final Entry[] ENTRIES = Entry.values();

    /** The amount of each entry, in Flakes. */
    private final long[] amounts = new long[ENTRIES.length];

    /**
     * Create a ledger, with nothing in it.
     */
    Ledger()
    {
        super();
    }

    /**
     * Add an amount.
     * 
     * @param entry Why it comes or goes.
     * @param amount The amount, in Flakes, positive in both cases.
     */
    void add(Entry entry, long amount)
    {
        amounts[entry.ordinal()] += amount;
    }

    /**
     * Get what came or went.
     * 
     * @param entry Why.
     * @return The amount, in Flakes, positive in both cases.
     */
    public long get(Entry entry)
    {
        return amounts[entry.ordinal()];
    }

    /**
     * Get all that came.
     * 
     * @return The amount, in Flakes.
     */
    public long getIncome()
    {
        return sum(true);
    }

    /**
     * Get all that went.
     * 
     * @return The amount, in Flakes, positive.
     */
    public long getCosts()
    {
        return sum(false);
    }

    /**
     * Get what is left.
     * 
     * @return The amount, in Flakes, negative when more went than came.
     */
    public long getResult()
    {
        return getIncome() - getCosts();
    }

    /**
     * Add the entries of a side.
     * 
     * @param income Whether money comes.
     * @return The amount, in Flakes.
     */
    private long sum(boolean income)
    {
        long total = 0;
        for (final Entry entry : ENTRIES)
        {
            if (entry.isIncome() == income)
            {
                total += amounts[entry.ordinal()];
            }
        }
        return total;
    }
}
