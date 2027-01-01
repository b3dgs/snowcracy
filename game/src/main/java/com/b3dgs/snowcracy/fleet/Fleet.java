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
package com.b3dgs.snowcracy.fleet;

import java.util.function.IntSupplier;
import java.util.function.LongConsumer;
import java.util.function.LongPredicate;

import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * The snow groomers of a resort. Each one needs a place in a garage, and works from the night after it is bought.
 */
public final class Fleet
{
    /** The name of the groomers in a saved game. */
    private static final String COUNT_KEY = "count";
    /** The name of those that worked in the last night. */
    private static final String WORKED_KEY = "worked";

    /** What a groomer does and costs. */
    private final FleetRules rules;
    /** Gives the places in the garages that are built. */
    private final IntSupplier places;
    /** Tells whether something more can be paid. */
    private final LongPredicate purse;
    /** Pays, or receives what is under 0. */
    private final LongConsumer payer;
    /** The groomers. */
    private int count;
    /** Those that worked in the last night. */
    private int worked;
    /** The groomers the runs need. */
    private int needed;
    /** Counts those bought and sold. */
    private int changes;

    /**
     * Create without any groomer.
     * 
     * @param rules What a groomer does and costs.
     * @param places Gives the places in the garages that are built.
     * @param purse Tells whether something more can be paid, in Flakes.
     * @param payer Pays, in Flakes, or receives what is under 0.
     */
    public Fleet(FleetRules rules, IntSupplier places, LongPredicate purse, LongConsumer payer)
    {
        super();
        this.rules = rules;
        this.places = places;
        this.purse = purse;
        this.payer = payer;
    }

    /**
     * Start with some groomers, without paying them.
     * 
     * @param groomers The count.
     */
    public void start(int groomers)
    {
        count = groomers;
        worked = groomers;
    }

    /**
     * Get what a groomer does and costs.
     * 
     * @return The rules.
     */
    public FleetRules getRules()
    {
        return rules;
    }

    /**
     * Get the groomers.
     * 
     * @return The count.
     */
    public int getCount()
    {
        return count;
    }

    /**
     * Get the places in the garages.
     * 
     * @return The groomers they can take.
     */
    public int getPlaces()
    {
        return places.getAsInt();
    }

    /**
     * Set the runs to groom.
     * 
     * @param kilometers Their length, in kilometers.
     */
    public void setRuns(double kilometers)
    {
        needed = rules.getNeeded(kilometers);
    }

    /**
     * Get the groomers the runs need.
     * 
     * @return The count.
     */
    public int getNeeded()
    {
        return needed;
    }

    /**
     * Get the groomers to buy for the runs.
     * 
     * @return The count, 0 when there are enough.
     */
    public int getMissing()
    {
        return Math.max(0, needed - count);
    }

    /**
     * Tell whether a garage has a place for one more.
     * 
     * @return <code>true</code> if one has.
     */
    public boolean hasPlace()
    {
        return count < getPlaces();
    }

    /**
     * Tell whether one more can be bought.
     * 
     * @return <code>true</code> with a place and enough money.
     */
    public boolean isBuyable()
    {
        return hasPlace() && purse.test(rules.price());
    }

    /**
     * Buy a groomer.
     * 
     * @return <code>false</code> if it cannot be: nothing changes.
     */
    public boolean buy()
    {
        final boolean possible = isBuyable();
        if (possible)
        {
            count++;
            changes++;
            payer.accept(rules.price());
        }
        return possible;
    }

    /**
     * Sell a groomer.
     * 
     * @return <code>false</code> without any.
     */
    public boolean sell()
    {
        final boolean possible = count > 0;
        if (possible)
        {
            count--;
            changes++;
            payer.accept(-rules.getResale());
        }
        return possible;
    }

    /**
     * Get how often one was bought or sold.
     * 
     * @return The count.
     */
    public int getChanges()
    {
        return changes;
    }

    /**
     * End a day: all of them work in the night.
     */
    public void pass()
    {
        worked = count;
    }

    /**
     * Get the drivers they need.
     * 
     * @return The people.
     */
    public int getDrivers()
    {
        return count * rules.drivers();
    }

    /**
     * Get what they could do in the last night.
     * 
     * @return The runs, in kilometers of a usual night.
     */
    public double getLastReach()
    {
        return worked * rules.reach();
    }

    /**
     * Get what they can do in the next night.
     * 
     * @return The runs, in kilometers of a usual night.
     */
    public double getReach()
    {
        return count * rules.reach();
    }

    /**
     * Get what they are worth.
     * 
     * @return What they cost, in Flakes.
     */
    public long getValue()
    {
        return count * rules.price();
    }

    /**
     * Write the groomers for a saved game.
     * 
     * @param file Where to write.
     */
    public void write(StateWriter file)
    {
        file.put(COUNT_KEY, count);
        file.put(WORKED_KEY, worked);
    }

    /**
     * Read the groomers of a saved game.
     * 
     * @param file What was written.
     */
    public void read(StateReader file)
    {
        count = Math.max(0, file.getInt(COUNT_KEY, 0));
        worked = Math.max(0, file.getInt(WORKED_KEY, count));
    }
}
