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
import java.util.EnumSet;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;
import java.util.function.Predicate;
import java.util.stream.IntStream;

import com.b3dgs.snowcracy.resort.Cable;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * What the player took over from the game, and what the player asks of each lift and run. What is kept closed
 * stays so whoever does the work. The other orders are kept when the game does the work again, and followed only while
 * the player does it.
 */
public final class Orders
{
    /** The meters in a kilometer. */
    private static final double KILOMETER = 1000;
    /** The name of the lifts kept closed in a saved game. */
    private static final String LIFTS_KEY = "closedLifts";
    /** The name of the runs kept closed in a saved game. */
    private static final String CLOSED_KEY = "closedRuns";
    /** The name of the runs opened early in a saved game. */
    private static final String OPEN_KEY = "openRuns";
    /** The name of the runs that are not groomed in a saved game. */
    private static final String ROUGH_KEY = "roughRuns";
    /** The name of the lifts to overhaul. */
    private static final String OVERHAULS_KEY = "overhauls";

    /** What the player does. */
    private final Set<Automation> manual = EnumSet.noneOf(Automation.class);
    /** The lifts kept closed. */
    private final Set<Cable> lifts = new HashSet<>();
    /** The orders of the runs that do not open by themselves, by their line. */
    private final Map<Path, Order> runs = new IdentityHashMap<>();
    /** The lines of the runs that are not groomed. */
    private final Set<Path> rough = Collections.newSetFromMap(new IdentityHashMap<>());
    /** The lifts the player wants to overhaul. */
    private final Set<Cable> overhauls = new HashSet<>();

    /**
     * Create the orders: the game does everything.
     */
    Orders()
    {
        super();
    }

    /**
     * Tell whether the game does something by itself.
     * 
     * @param automation What it does.
     * @return <code>false</code> if the player does it.
     */
    public boolean isAutomatic(Automation automation)
    {
        return !manual.contains(automation);
    }

    /**
     * Give something to the player, or back to the game.
     * 
     * @param automation What is done.
     */
    public void toggle(Automation automation)
    {
        if (!manual.remove(automation))
        {
            manual.add(automation);
        }
    }

    /**
     * Get what is asked of a lift.
     * 
     * @param resort Its resort.
     * @param lift The lift.
     * @return The order, never {@link Order#OPEN}: the wind and the snow under a lift are not for the player to judge.
     */
    public Order getLift(Resort resort, Lift lift)
    {
        return lifts.contains(Cable.of(resort, lift)) ? Order.CLOSED : Order.AUTOMATIC;
    }

    /**
     * Ask something of a lift.
     * 
     * @param resort Its resort.
     * @param lift The lift.
     * @param order The order: a lift is closed or not.
     */
    public void setLift(Resort resort, Lift lift, Order order)
    {
        if (order == Order.CLOSED)
        {
            lifts.add(Cable.of(resort, lift));
        }
        else
        {
            lifts.remove(Cable.of(resort, lift));
        }
    }

    /**
     * Get what is asked of a run.
     * 
     * @param run The run.
     * @return The order, {@link Order#OPEN} only while the player opens the runs.
     */
    public Order getRun(Run run)
    {
        final Order order = runs.getOrDefault(run.path(), Order.AUTOMATIC);
        return order == Order.OPEN && isAutomatic(Automation.OPENING) ? Order.AUTOMATIC : order;
    }

    /**
     * Ask something of a run.
     * 
     * @param run The run.
     * @param order The order.
     */
    public void setRun(Run run, Order order)
    {
        runs.put(run.path(), order);
    }

    /**
     * Tell whether a run is groomed when it is open.
     * 
     * @param run The run.
     * @return <code>true</code> if it is, never for a ski route.
     */
    public boolean isGroomed(Run run)
    {
        return !run.grade().isRoute() && (isAutomatic(Automation.GROOMING) || !rough.contains(run.path()));
    }

    /**
     * Measure the runs to groom.
     * 
     * @param resort The resort.
     * @param counted Tells which runs to count.
     * @return Their length, in kilometers.
     */
    public double measure(Resort resort, Predicate<Run> counted)
    {
        return resort.runs()
                     .stream()
                     .filter(run -> isGroomed(run) && counted.test(run))
                     .mapToDouble(run -> run.profile().length() / KILOMETER)
                     .sum();
    }

    /**
     * Groom a run, or no longer.
     * 
     * @param run The run.
     */
    public void toggleGrooming(Run run)
    {
        if (!rough.remove(run.path()))
        {
            rough.add(run.path());
        }
    }

    /**
     * Check if the player wants the next overhaul of a lift.
     * 
     * @param resort Its resort.
     * @param lift The lift.
     * @return <code>true</code> if so.
     */
    public boolean isOverhauled(Resort resort, Lift lift)
    {
        return overhauls.contains(Cable.of(resort, lift));
    }

    /**
     * Ask to overhaul a lift with the next works, or not anymore.
     * 
     * @param resort Its resort.
     * @param lift The lift.
     */
    public void toggleOverhaul(Resort resort, Lift lift)
    {
        final Cable cable = Cable.of(resort, lift);
        if (!overhauls.remove(cable))
        {
            overhauls.add(cable);
        }
    }

    /**
     * Forget the overhauls, once they are done.
     */
    public void endOverhauls()
    {
        overhauls.clear();
    }

    /**
     * Write the orders for a saved game, by the place of the lifts and runs in the resort.
     * 
     * @param resort The resort.
     * @param file Where to write.
     */
    public void write(Resort resort, StateWriter file)
    {
        for (final Automation automation : Automation.values())
        {
            file.put(automation.name(), isAutomatic(automation));
        }
        file.put(LIFTS_KEY,
                 find(resort.lifts().size(), i -> lifts.contains(Cable.of(resort, resort.lifts().get(i)))));
        file.put(CLOSED_KEY, findRuns(resort, Order.CLOSED));
        file.put(OPEN_KEY, findRuns(resort, Order.OPEN));
        file.put(OVERHAULS_KEY, find(resort.lifts().size(), i -> isOverhauled(resort, resort.lifts().get(i))));
        file.put(ROUGH_KEY, find(resort.runs().size(), i -> rough.contains(resort.runs().get(i).path())));
    }

    /**
     * Read the orders again from a saved game.
     * 
     * @param resort The resort, read before.
     * @param file What was written.
     * @throws IndexOutOfBoundsException If it does not fit.
     */
    public void read(Resort resort, StateReader file)
    {
        manual.clear();
        for (final Automation automation : Automation.values())
        {
            if (!file.getBoolean(automation.name(), true))
            {
                manual.add(automation);
            }
        }
        lifts.clear();
        for (final int index : file.getInts(LIFTS_KEY))
        {
            lifts.add(Cable.of(resort, resort.lifts().get(index)));
        }
        runs.clear();
        for (final int index : file.getInts(CLOSED_KEY))
        {
            setRun(resort.runs().get(index), Order.CLOSED);
        }
        for (final int index : file.getInts(OPEN_KEY))
        {
            setRun(resort.runs().get(index), Order.OPEN);
        }
        overhauls.clear();
        for (final int index : file.getInts(OVERHAULS_KEY))
        {
            overhauls.add(Cable.of(resort, resort.lifts().get(index)));
        }
        rough.clear();
        for (final int index : file.getInts(ROUGH_KEY))
        {
            rough.add(resort.runs().get(index).path());
        }
    }

    /**
     * Find the runs with an order.
     * 
     * @param resort The resort.
     * @param order The order.
     * @return Their places.
     */
    private int[] findRuns(Resort resort, Order order)
    {
        return find(resort.runs().size(), i -> runs.get(resort.runs().get(i).path()) == order);
    }

    /**
     * Find places.
     * 
     * @param count The count of places.
     * @param kept Tells which ones to keep.
     * @return The places kept.
     */
    private static int[] find(int count, IntPredicate kept)
    {
        return IntStream.range(0, count).filter(kept).toArray();
    }
}
