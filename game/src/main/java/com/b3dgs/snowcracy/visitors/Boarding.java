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

import java.util.Map;

import com.b3dgs.snowcracy.resort.LiftFamily;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.terrain.Terrain;
import com.b3dgs.snowcracy.weather.SnowDay;

/**
 * What is left of the pleasure of a day on a snowboard, against the same one on skis, for each level.
 */
final class Boarding
{
    /** The levels. */
    private static final SkiLevel[] LEVELS = SkiLevel.values();

    /** What the lifts leave to each level, from 0 to 1. */
    private final double[] lifts = new double[LEVELS.length];
    /** What the snow leaves to each level, from 0 to 1. */
    private final double[] snows = new double[LEVELS.length];

    /**
     * Judge a day.
     * 
     * @param rules What the equipment changes.
     * @param traffic The skiers of the day.
     * @param terrain The ground.
     * @param day The snow, hour by hour.
     */
    Boarding(GearOpinion rules, Traffic traffic, Terrain terrain, SnowDay day)
    {
        super();
        final Resort resort = traffic.getTrails().getResort();
        final double[] rides = new double[LEVELS.length];
        final double[] lengths = new double[LEVELS.length];
        int index = 0;
        for (final Leg leg : traffic.getTrails().getLegs())
        {
            if (leg.isRun())
            {
                final double mark = DayJudge.getSnow(leg,
                                                     terrain,
                                                     day,
                                                     quality -> rules.snows().get(quality).doubleValue());
                add(snows, lengths, traffic, index, leg.length(), mark);
            }
            else if (Traffic.isQueued(leg))
            {
                final boolean drag = resort.lifts().get(leg.index()).type().getFamily() == LiftFamily.SURFACE;
                add(lifts, rides, traffic, index, 1, drag ? rules.drag() : 1);
            }
            index++;
        }
        for (int i = 0; i < LEVELS.length; i++)
        {
            lifts[i] = rides[i] > 0 ? lifts[i] / rides[i] : 1;
            snows[i] = lengths[i] > 0 ? snows[i] / lengths[i] : 1;
        }
    }

    /**
     * Join a day with those spent in the resorts linked.
     * 
     * @param own The day in the resort.
     * @param others The days there, and the share of the day of each level spent there.
     */
    Boarding(Boarding own, Map<Boarding, double[]> others)
    {
        super();
        for (int i = 0; i < LEVELS.length; i++)
        {
            lifts[i] = own.lifts[i];
            snows[i] = own.snows[i];
            for (final Map.Entry<Boarding, double[]> other : others.entrySet())
            {
                lifts[i] += other.getValue()[i] * (other.getKey().lifts[i] - own.lifts[i]);
                snows[i] += other.getValue()[i] * (other.getKey().snows[i] - own.snows[i]);
            }
        }
    }

    /**
     * Add what each level finds on a leg.
     * 
     * @param sums The marks to change.
     * @param weights What they count for, to change.
     * @param traffic The skiers of the day.
     * @param index The leg.
     * @param weight How much it counts for each skier.
     * @param mark Its mark.
     */
    private static void add(double[] sums, double[] weights, Traffic traffic, int index, double weight, double mark)
    {
        for (int i = 0; i < LEVELS.length; i++)
        {
            final double share = traffic.getShare(LEVELS[i], index) * weight;
            sums[i] += share * mark;
            weights[i] += share;
        }
    }

    /**
     * Get what the lifts leave.
     * 
     * @param level The level.
     * @return From 0 to 1, 1 without any lift that pulls its skiers on the snow.
     */
    double getLifts(SkiLevel level)
    {
        return lifts[level.ordinal()];
    }

    /**
     * Get what the snow leaves.
     * 
     * @param level The level.
     * @return From 0 to 1.
     */
    double getSnows(SkiLevel level)
    {
        return snows[level.ordinal()];
    }
}
