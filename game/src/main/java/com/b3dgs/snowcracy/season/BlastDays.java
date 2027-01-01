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
package com.b3dgs.snowcracy.season;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.b3dgs.snowcracy.avalanche.DangerLevel;
import com.b3dgs.snowcracy.economy.Budget;
import com.b3dgs.snowcracy.economy.Entry;
import com.b3dgs.snowcracy.operation.Status;
import com.b3dgs.snowcracy.operation.Works;
import com.b3dgs.snowcracy.resort.BlastCover;
import com.b3dgs.snowcracy.resort.BlastLine;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.terrain.Terrain;
import com.b3dgs.snowcracy.weather.Weather;

/**
 * The blasting lines of a resort, day after day: when avalanches threaten, they drop their charges before the lifts
 * open, and the runs under them are safe until the next morning.
 */
public final class BlastDays
{
    /** The name of the lines used today in a saved game. */
    private static final String FIRED_KEY = "fired";

    /** What the lines follow. */
    private final BlastRules rules;
    /** Tells which runs are safe. */
    private final BlastCover cover;
    /** What is built. */
    private final Works works;
    /** The slope from which avalanches can close a groomed run, in percent. */
    private final double steep;
    /** The lines. */
    private List<BlastLine> lines = List.of();
    /** Whether each line can work today. */
    private List<Status> statuses = List.of();
    /** The lines that dropped their charges today. */
    private final Set<BlastLine> dropped = new LinkedHashSet<>();
    /** The same lines, for the others to read. */
    private final Collection<BlastLine> fired = Collections.unmodifiableSet(dropped);
    /** The danger of the day. */
    private DangerLevel danger = DangerLevel.LOW;

    /**
     * Create the days.
     * 
     * @param rules What the lines follow.
     * @param terrain The ground.
     * @param works What is built.
     * @param steep The slope from which avalanches can close a groomed run, in percent.
     */
    BlastDays(BlastRules rules, Terrain terrain, Works works, double steep)
    {
        super();
        this.rules = rules;
        this.works = works;
        this.steep = steep;
        cover = new BlastCover(terrain);
    }

    /**
     * Prepare the lines, and use them if avalanches threaten.
     * 
     * @param resort The resort.
     * @param winter Whether it is the winter season.
     * @param weather The weather of the day.
     * @param level The danger of avalanches.
     * @param automatic Whether they work by themselves.
     */
    void open(Resort resort, boolean winter, Weather weather, DangerLevel level, boolean automatic)
    {
        danger = level;
        lines = resort.blasts();
        dropped.retainAll(lines);
        final List<Status> states = new ArrayList<>();
        for (final BlastLine line : lines)
        {
            final Status status;
            if (!works.isBuilt(line))
            {
                status = Status.PLANNED;
            }
            else if (!winter)
            {
                status = Status.SEASON;
            }
            else
            {
                status = weather.getGusts(line.getTop()) > rules.gusts() ? Status.WIND : Status.OPEN;
            }
            states.add(status);
            if (automatic && status == Status.OPEN && danger.isAtLeast(rules.level()))
            {
                dropped.add(line);
            }
        }
        statuses = List.copyOf(states);
    }

    /**
     * Tell whether the player can use a line now.
     * 
     * @param index The index of the line.
     * @return <code>false</code> if it cannot work today, was already used or has nothing to set off.
     */
    public boolean isReady(int index)
    {
        return statuses.get(index) == Status.OPEN && !isFired(index) && danger.isAtLeast(rules.least());
    }

    /**
     * Use a line, if it is ready. The resort has to be opened again after.
     * 
     * @param index The index of the line.
     */
    public void fire(int index)
    {
        if (isReady(index))
        {
            dropped.add(lines.get(index));
        }
    }

    /**
     * Tell whether a run is safe today, whatever the danger is.
     * 
     * @param run The run.
     * @return <code>true</code> if the slopes around it were blasted.
     */
    public boolean isSafe(Run run)
    {
        return cover.isSafe(run.path(), dropped);
    }

    /**
     * Get the runs of a plan that avalanches can close, and that lines would make safe.
     * 
     * @param resort The plan.
     * @param used The lines.
     * @return The runs.
     */
    public List<Run> getSafe(Resort resort, Collection<BlastLine> used)
    {
        final List<Run> safe = new ArrayList<>();
        for (final Run run : resort.runs())
        {
            if (isThreatened(run) && cover.isSafe(run.path(), used))
            {
                safe.add(run);
            }
        }
        return safe;
    }

    /**
     * Tell whether a run that avalanches can close is safe today.
     * 
     * @param run The run.
     * @return <code>true</code> if the slopes around it were blasted.
     */
    public boolean isHelped(Run run)
    {
        return isThreatened(run) && isSafe(run);
    }

    /**
     * Tell whether avalanches can close a run.
     * 
     * @param run The run.
     * @return <code>true</code> if they can.
     */
    private boolean isThreatened(Run run)
    {
        return run.grade().isRoute() || run.profile().steepestSlope() >= steep;
    }

    /**
     * Pay the charges of the day that ends.
     * 
     * @param budget The money.
     */
    void settle(Budget budget)
    {
        budget.spend(Entry.BLASTS, rules.getCost(dropped.stream().mapToInt(line -> line.drops().size()).sum()));
        dropped.clear();
    }

    /**
     * Get what the lines follow.
     * 
     * @return The rules.
     */
    public BlastRules getRules()
    {
        return rules;
    }

    /**
     * Get whether a line can work today.
     * 
     * @param index The index of the line.
     * @return Its status.
     */
    public Status getStatus(int index)
    {
        return statuses.get(index);
    }

    /**
     * Tell whether a line dropped its charges today.
     * 
     * @param index The index of the line.
     * @return <code>true</code> if it did.
     */
    public boolean isFired(int index)
    {
        return dropped.contains(lines.get(index));
    }

    /**
     * Get the lines that dropped their charges today.
     * 
     * @return The lines, the first ones used first: always the same collection, which follows the days.
     */
    public Collection<BlastLine> getFired()
    {
        return fired;
    }

    /**
     * Tell whether a line can be removed: in the works season, or as long as it is only planned.
     * 
     * @param index The index of the line.
     * @return <code>true</code> if it can.
     */
    public boolean isRemovable(int index)
    {
        final Status status = statuses.get(index);
        return status == Status.PLANNED || status == Status.SEASON;
    }

    /**
     * Write the day for a saved game.
     * 
     * @param resort The resort.
     * @param file Where to write.
     */
    void write(Resort resort, StateWriter file)
    {
        file.put(FIRED_KEY, dropped.stream().mapToInt(resort.blasts()::indexOf).filter(index -> index >= 0).toArray());
    }

    /**
     * Read the day again.
     * 
     * @param resort The resort, read before.
     * @param file What was written.
     * @throws IndexOutOfBoundsException If it does not fit.
     */
    void read(Resort resort, StateReader file)
    {
        dropped.clear();
        for (final int index : file.getInts(FIRED_KEY))
        {
            dropped.add(resort.blasts().get(index));
        }
    }
}
