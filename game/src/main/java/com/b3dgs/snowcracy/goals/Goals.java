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
package com.b3dgs.snowcracy.goals;

import java.util.function.ToDoubleFunction;

import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * What the resorts of the player achieved: the best of each goal, and when its last level was reached. Nothing that is
 * reached is ever lost.
 */
public final class Goals
{
    /** The days a new level is told. */
    private static final int FRESH = 14;
    /** The day of a level that was there at the start. */
    private static final int START = -1;
    /** The goals. */
    private static final Goal[] ALL = Goal.values();
    /** The name of the best value in a saved game. */
    private static final String BEST_KEY = "best";
    /** The name of the day of the last level in a saved game. */
    private static final String DAY_KEY = "day";

    /** What each goal needs. */
    private final GoalRules rules;
    /** The best value of each goal. */
    private final double[] best = new double[ALL.length];
    /** The day the last level of each goal was reached, {@link #START} for one that was there at the start. */
    private final int[] days = new int[ALL.length];
    /** The goal reached last, <code>null</code> for none. */
    private Goal latest;

    /**
     * Create without anything achieved.
     * 
     * @param rules What each goal needs.
     */
    public Goals(GoalRules rules)
    {
        super();
        this.rules = rules;
    }

    /**
     * Take what is there at the start: it is achieved, but not told as new.
     * 
     * @param measure The value of each goal.
     */
    public void start(ToDoubleFunction<Goal> measure)
    {
        follow(measure, START);
        latest = null;
    }

    /**
     * Follow the resorts.
     * 
     * @param measure The value of each goal today.
     * @param day The day.
     */
    public void follow(ToDoubleFunction<Goal> measure, int day)
    {
        for (int i = 0; i < ALL.length; i++)
        {
            final double value = measure.applyAsDouble(ALL[i]);
            if (value > best[i])
            {
                final int before = getLevel(ALL[i]);
                best[i] = value;
                if (getLevel(ALL[i]) > before)
                {
                    days[i] = day;
                    latest = ALL[i];
                }
            }
        }
    }

    /**
     * Get the best value of a goal.
     * 
     * @param goal The goal.
     * @return The value.
     */
    public double getBest(Goal goal)
    {
        return best[goal.ordinal()];
    }

    /**
     * Get the level reached.
     * 
     * @param goal The goal.
     * @return The level, 0 before the first one.
     */
    public int getLevel(Goal goal)
    {
        return rules.get(goal).getLevel(best[goal.ordinal()]);
    }

    /**
     * Get what the next level of a goal needs.
     * 
     * @param goal The goal.
     * @return The value, the one of the last level when there are no more.
     */
    public double getTarget(Goal goal)
    {
        return rules.get(goal).getTarget(getLevel(goal) + 1);
    }

    /**
     * Get the levels reached.
     * 
     * @return Their number, all goals together.
     */
    public int count()
    {
        int count = 0;
        for (final Goal goal : ALL)
        {
            count += getLevel(goal);
        }
        return count;
    }

    /**
     * Get what was just reached.
     * 
     * @param day The day.
     * @return The goal, <code>null</code> without anything new.
     */
    public Goal getNew(int day)
    {
        return latest != null && day - days[latest.ordinal()] < FRESH ? latest : null;
    }

    /**
     * Write what is achieved for a saved game.
     * 
     * @param file Where to write.
     */
    public void write(StateWriter file)
    {
        for (final Goal goal : ALL)
        {
            file.putPart(goal.name(), part ->
            {
                part.put(BEST_KEY, best[goal.ordinal()]);
                part.put(DAY_KEY, days[goal.ordinal()]);
            });
        }
    }

    /**
     * Read what is achieved again from a saved game.
     * 
     * @param file What was written.
     */
    public void read(StateReader file)
    {
        latest = null;
        for (final Goal goal : ALL)
        {
            final StateReader part = file.getPart(goal.name());
            best[goal.ordinal()] = part.getDouble(BEST_KEY, 0);
            days[goal.ordinal()] = part.getInt(DAY_KEY, START);
            if (getLevel(goal) > 0
                && days[goal.ordinal()] != START
                && (latest == null || days[goal.ordinal()] >= days[latest.ordinal()]))
            {
                latest = goal;
            }
        }
    }
}
