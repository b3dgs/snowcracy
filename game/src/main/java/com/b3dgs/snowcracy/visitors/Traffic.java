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
package com.b3dgs.snowcracy.visitors;

import java.util.Arrays;
import java.util.List;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.snowpark.ParkDay;

/**
 * Where the skiers of a day go and how long they wait at the lifts. Each level chooses its next leg by its tastes, by
 * where it leads and by the queue. The queues grow until each lift carries no more than it can.
 */
public final class Traffic
{
    /** The meters of a kilometer. */
    static final double KILOMETER = 1000;
    /** The seconds of an hour. */
    static final double HOUR = 3600;
    /** The seconds of a minute. */
    static final double MINUTE = 60;
    /** The levels. */
    private static final SkiLevel[] LEVELS = SkiLevel.values();
    /** The times the queues are corrected. */
    private static final int ROUNDS = 40;
    /** The steps of the skiers between two corrections. */
    private static final int WALK = 10;
    /** The share of the visitors who ski at the same time. */
    private static final double SKIING = 0.75;
    /** How fast the queues are corrected. */
    private static final double CORRECTION = 0.5;
    /** The queue of a lift that is just full, since the skiers never come evenly, in seconds. */
    private static final double RUSH = 180;
    /** The longest queue: nobody waits more, in seconds. */
    private static final double LONGEST = 2400;
    /** The queue that makes half of the skiers go elsewhere, in seconds. */
    private static final double ELSEWHERE = 600;
    /** How much a ride down is liked. */
    private static final double RIDE_DOWN = 0.12;

    /** The trails. */
    private final Trails trails;
    /** Their legs. */
    private final Leg[] legs;
    /** The place reached through the best way from each node, by level. */
    private final double[][] values;
    /** The chances to choose each leg at its node, by level. */
    private final double[][] chances;
    /** The share of the steps of the skiers on each leg, by level. */
    private final double[][] steps;
    /** The share of the skiers who start at each node. */
    private final double[] starts;
    /** The skiers of each level. */
    private final double[] skiers = new double[LEVELS.length];
    /** The queue of each lift that limits it, in seconds. */
    private final double[] queues;
    /** The skiers who take each lift, in an hour. */
    private final double[] loads;
    /** The skiers who go down each leg of a run, in an hour. */
    private final double[] streams;
    /** The skiers on each meter of each leg of a run. */
    private final double[] skied;
    /** How crowded the resort is, <code>null</code> until the skiers are counted. */
    private DayCrowding crowding;

    /**
     * Send the skiers on the trails.
     * 
     * @param trails The trails.
     * @param people The visitors of each level.
     * @param heights The share of those who start from the car park on the heights.
     */
    Traffic(Trails trails, int[] people, double heights)
    {
        super();
        this.trails = trails;
        starts = trails.getStarts(heights);
        legs = trails.getLegs().toArray(new Leg[0]);
        values = new double[LEVELS.length][trails.countNodes()];
        chances = new double[LEVELS.length][legs.length];
        steps = new double[LEVELS.length][legs.length];
        queues = new double[trails.getResort().lifts().size()];
        loads = new double[queues.length];
        streams = new double[legs.length];
        skied = new double[legs.length];
        if (legs.length > 0)
        {
            for (int i = 0; i < LEVELS.length; i++)
            {
                skiers[i] = people[i] * SKIING;
                value(LEVELS[i], values[i]);
            }
            settle();
        }
    }

    /**
     * Count the skiers of each place.
     * 
     * @param rules What the visitors follow.
     * @param park The snowpark, with its riders.
     */
    void count(VisitorRules rules, ParkDay park)
    {
        crowding = new DayCrowding(rules, this, park);
    }

    /**
     * Get how crowded the resort is.
     * 
     * @return The crowd of each run, of each lift and of the snowpark, <code>null</code> until it is counted.
     */
    public DayCrowding getCrowding()
    {
        return crowding;
    }

    /**
     * Get where a skier starts the day.
     * 
     * @param drawn A number drawn from 0 to 1.
     * @return The node: the town, or the station near the car park on the heights.
     */
    public int getStart(double drawn)
    {
        double left = drawn;
        for (int i = 0; i < starts.length; i++)
        {
            left -= starts[i];
            if (left < 0)
            {
                return i;
            }
        }
        return 0;
    }

    /**
     * Get how full a lift is.
     * 
     * @param lift The index of the lift.
     * @return The part of its seats that are taken, from 0 to 1.
     */
    public double getUse(int lift)
    {
        return Math.min(1, loads[lift] / getCapacity(lift));
    }

    /**
     * Get the trails.
     * 
     * @return The trails.
     */
    public Trails getTrails()
    {
        return trails;
    }

    /**
     * Get how long skiers wait for a lift.
     * 
     * @param lift The index of the lift.
     * @return The time, in seconds.
     */
    public double getWait(int lift)
    {
        final double use = getUse(lift);
        return Math.min(LONGEST, queues[lift] + RUSH * use * use * use);
    }

    /**
     * Get the skiers who take a lift.
     * 
     * @param lift The index of the lift.
     * @return The skiers in an hour.
     */
    public double getLoad(int lift)
    {
        return loads[lift];
    }

    /**
     * Get the skiers who go down a run.
     * 
     * @param run The index of the run.
     * @return The skiers in an hour, where there are the most.
     */
    public double getFlow(int run)
    {
        double flow = 0;
        for (int i = 0; i < legs.length; i++)
        {
            if (legs[i].isRun() && legs[i].index() == run)
            {
                flow = Math.max(flow, streams[i]);
            }
        }
        return flow;
    }

    /**
     * Get the skiers who are on a leg of a run at the same time.
     * 
     * @param leg The index of the leg.
     * @return The skiers on each meter of its length.
     */
    double getSkiers(int leg)
    {
        return skied[leg];
    }

    /**
     * Get the chance that a skier takes a leg at the node where it starts.
     * 
     * @param level The level.
     * @param leg The index of the leg.
     * @return The chance, from 0 to 1.
     */
    public double getChance(SkiLevel level, int leg)
    {
        return chances[level.ordinal()][leg];
    }

    /**
     * Get the share of the steps of the skiers on a leg.
     * 
     * @param level The level.
     * @param leg The index of the leg.
     * @return The share, from 0 to 1.
     */
    public double getShare(SkiLevel level, int leg)
    {
        return steps[level.ordinal()][leg];
    }

    /**
     * Get the lift with the longest queue.
     * 
     * @return Its index, negative without any lift.
     */
    public int getSlowest()
    {
        int slowest = -1;
        for (int i = 0; i < queues.length; i++)
        {
            if (loads[i] > 0 && (slowest < 0 || getWait(i) > getWait(slowest)))
            {
                slowest = i;
            }
        }
        return slowest;
    }

    /**
     * Get the time of a leg, without queue.
     * 
     * @param level The level of the skier.
     * @param leg The leg.
     * @return The time, in seconds.
     */
    public double getTime(SkiLevel level, Leg leg)
    {
        return leg.isRun() ? leg.length() / level.getSpeed()
                           : getLift(leg.index()).type().getFigures().getTime(leg.length());
    }

    /**
     * Find how good the worst run of the best way from each node is, for a way that never ends.
     * 
     * @param level The level.
     * @param best How good each node is, filled.
     */
    private void value(SkiLevel level, double[] best)
    {
        Arrays.fill(best, 1);
        boolean changed = true;
        while (changed)
        {
            changed = false;
            for (int node = 0; node < best.length; node++)
            {
                double value = 0;
                for (final Integer exit : trails.getExits(node))
                {
                    final Leg leg = legs[exit.intValue()];
                    final double way = Math.min(getTaste(level, leg), best[leg.to()]);
                    value = Math.max(value, way);
                }
                if (value < best[node])
                {
                    best[node] = value;
                    changed = true;
                }
            }
        }
    }

    /**
     * Correct the queues until each lift carries what it can.
     */
    private void settle()
    {
        final double[][] places = new double[LEVELS.length][trails.countNodes()];
        for (final double[] place : places)
        {
            System.arraycopy(starts, 0, place, 0, place.length);
        }
        for (int round = 0; round < ROUNDS; round++)
        {
            Arrays.fill(streams, 0);
            Arrays.fill(skied, 0);
            final double[] lower = new double[queues.length];
            final double[] upper = new double[queues.length];
            double cycle = 0;
            double people = 0;
            for (int i = 0; i < LEVELS.length; i++)
            {
                choose(i);
                walk(i, places[i]);
                final double time = getStepTime(i);
                cycle += skiers[i] * time;
                people += skiers[i];
                count(i, skiers[i] * HOUR / time, lower, upper);
            }
            for (int i = 0; i < queues.length; i++)
            {
                loads[i] = Math.max(lower[i], upper[i]);
                final double excess = loads[i] / getCapacity(i) - 1;
                // A step is a ride or a run: skiers take a lift every two steps or so.
                final double reach = 2 * cycle / Math.max(1, people);
                queues[i] = Maths.clamp(queues[i] + CORRECTION * excess * reach, 0, LONGEST);
            }
        }
        for (int i = 0; i < queues.length; i++)
        {
            loads[i] = Math.min(loads[i], getCapacity(i));
        }
    }

    /**
     * Get the chances of each leg for a level.
     * 
     * @param level The index of the level.
     */
    private void choose(int level)
    {
        for (int node = 0; node < trails.countNodes(); node++)
        {
            final List<Integer> exits = trails.getExits(node);
            double total = 0;
            for (final Integer exit : exits)
            {
                final Leg leg = legs[exit.intValue()];
                final double wait = isQueued(leg) ? getWait(leg.index()) : 0;
                final double taste = Math.min(getTaste(LEVELS[level], leg), values[level][leg.to()]);
                // What is liked twice more is chosen four times more.
                final double chance = Math.max(Double.MIN_NORMAL, taste * taste) / (1 + wait / ELSEWHERE);
                chances[level][exit.intValue()] = chance;
                total += chance;
            }
            share(chances[level], exits, total);
        }
    }

    /**
     * Turn weights into chances.
     * 
     * @param weights The weights of the legs, changed for some of them.
     * @param exits The indexes of these ones.
     * @param total Their sum.
     */
    private static void share(double[] weights, List<Integer> exits, double total)
    {
        for (final Integer exit : exits)
        {
            weights[exit.intValue()] /= total;
        }
    }

    /**
     * Let the skiers of a level make some steps.
     * 
     * @param level The index of the level.
     * @param places The share of the skiers at each node, changed.
     */
    private void walk(int level, double[] places)
    {
        final double[] next = new double[places.length];
        for (int step = 0; step < WALK; step++)
        {
            double lost = 0;
            for (int node = 0; node < places.length; node++)
            {
                // Half of them stay, else all would go up then down together.
                next[node] += places[node] / 2;
                if (trails.getExits(node).isEmpty())
                {
                    lost += places[node] / 2;
                }
            }
            for (int node = 0; node < places.length; node++)
            {
                next[node] += lost * starts[node];
            }
            for (int i = 0; i < legs.length; i++)
            {
                next[legs[i].to()] += places[legs[i].from()] * chances[level][i] / 2;
            }
            System.arraycopy(next, 0, places, 0, next.length);
            Arrays.fill(next, 0);
        }
        for (int i = 0; i < legs.length; i++)
        {
            steps[level][i] = places[legs[i].from()] * chances[level][i];
        }
    }

    /**
     * Get the mean time of a step.
     * 
     * @param level The index of the level.
     * @return The time, in seconds.
     */
    private double getStepTime(int level)
    {
        double time = 0;
        for (int i = 0; i < legs.length; i++)
        {
            final double wait = isQueued(legs[i]) ? getWait(legs[i].index()) : 0;
            time += steps[level][i] * (getTime(LEVELS[level], legs[i]) + wait);
        }
        return Math.max(1, time);
    }

    /**
     * Count the skiers of a level on the lifts and on the runs.
     * 
     * @param level The index of the level.
     * @param rate The steps of all of them in an hour.
     * @param lower The skiers on the lower part of each lift, changed.
     * @param upper The skiers on the upper part of each lift, changed.
     */
    private void count(int level, double rate, double[] lower, double[] upper)
    {
        for (int i = 0; i < legs.length; i++)
        {
            final Leg leg = legs[i];
            final double flow = rate * steps[level][i];
            switch (leg.kind())
            {
                case RIDE ->
                {
                    lower[leg.index()] += flow;
                    upper[leg.index()] += flow;
                }
                case LOWER -> lower[leg.index()] += flow;
                case UPPER -> upper[leg.index()] += flow;
                case RUN ->
                {
                    streams[i] += flow;
                    skied[i] += flow / HOUR / LEVELS[level].getSpeed();
                }
                default ->
                {
                    // Cabins go down nearly empty.
                }
            }
        }
    }

    /**
     * Get how much a level likes a leg.
     * 
     * @param level The level.
     * @param leg The leg.
     * @return From 0 to 1.
     */
    private static double getTaste(SkiLevel level, Leg leg)
    {
        return switch (leg.kind())
        {
            case RUN -> level.getTaste(leg.grade());
            case DOWN, DOWN_LOWER, DOWN_UPPER -> RIDE_DOWN;
            default -> 1;
        };
    }

    /**
     * Tell whether skiers wait before a leg.
     * 
     * @param leg The leg.
     * @return <code>true</code> for a ride up.
     */
    public static boolean isQueued(Leg leg)
    {
        return !leg.isRun() && !leg.isRideDown();
    }

    /**
     * Get the skiers a lift can carry.
     * 
     * @param lift The index of the lift.
     * @return The skiers in an hour.
     */
    private double getCapacity(int lift)
    {
        return getLift(lift).type().getFigures().capacity();
    }

    /**
     * Get a lift.
     * 
     * @param index The index of the lift.
     * @return The lift.
     */
    private Lift getLift(int index)
    {
        return trails.getResort().lifts().get(index);
    }
}
