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

import java.util.Arrays;

import com.b3dgs.lionengine.RandomSource;

/**
 * What the planner looks for in a run of each grade.
 */
enum RunLevel
{
    // CHECKSTYLE OFF: MagicNumber (the table of the levels)
    /** Green runs. */
    GREEN(Grade.GREEN, new Slopes(0.12, 0.085, 0.36), 9, 2.6, 1.9, 0.3),
    /** Blue runs. */
    BLUE(Grade.BLUE, new Slopes(0.2, 0.16, 0.48), 8, 2.1, 1.6, 0.38),
    /** Red runs. */
    RED(Grade.RED, new Slopes(0.33, 0.27, 0.64), 8, 2.1, 1.2, 0.22),
    /** Black runs. */
    BLACK(Grade.BLACK, new Slopes(0.6, 0.42, 0.8), 9, 2.1, 1.2, 0.1),
    /** Ski routes, which the planner never makes by itself. */
    ROUTE(Grade.ROUTE, new Slopes(0.75, 0.42, 1), 7, 2.1, 1.6, 0);
    // CHECKSTYLE ON: MagicNumber

    /** The grade. */
    private final Grade grade;
    /** The slopes. */
    private final Slopes slopes;
    /** How much it avoids a ground that falls away sideways. */
    private final double tiltCost;
    /** The most length for a meter in a straight line. */
    private final double detour;
    /** The most turns, in radians for a kilometer. */
    private final double turns;
    /** The share of the runs of a real resort. */
    private final double share;

    /**
     * Create the level.
     * 
     * @param grade The grade.
     * @param slopes The slopes.
     * @param tiltCost How much it avoids a ground that falls away sideways.
     * @param detour The most length for a meter in a straight line.
     * @param turns The most turns, in radians for a kilometer.
     * @param share The share of the runs of a real resort.
     */
    RunLevel(Grade grade, Slopes slopes, double tiltCost, double detour, double turns, double share)
    {
        this.grade = grade;
        this.slopes = slopes;
        this.tiltCost = tiltCost;
        this.detour = detour;
        this.turns = turns;
        this.share = share;
    }

    /**
     * Draw the order in which to try the levels, the most common ones often first.
     * 
     * @param random The generator of the resort.
     * @return Every level of the groomed runs once.
     */
    static RunLevel[] draw(RandomSource random)
    {
        final RunLevel[] order = Arrays.copyOf(values(), ROUTE.ordinal());
        for (int i = 0; i < order.length; i++)
        {
            double total = 0;
            for (int j = i; j < order.length; j++)
            {
                total += order[j].share;
            }
            double left = random.nextDouble() * total;
            int pick = i;
            left -= order[pick].share;
            while (left > 0 && pick < order.length - 1)
            {
                pick++;
                left -= order[pick].share;
            }
            // The other levels keep their order.
            final RunLevel picked = order[pick];
            System.arraycopy(order, i, order, i + 1, pick - i);
            order[i] = picked;
        }
        return order;
    }

    /**
     * Get the grade.
     * 
     * @return The grade.
     */
    Grade getGrade()
    {
        return grade;
    }

    /**
     * Get the slopes.
     * 
     * @return The slopes.
     */
    Slopes getSlopes()
    {
        return slopes;
    }

    /**
     * Get how much it avoids a ground that falls away sideways.
     * 
     * @return The cost of a meter for a slope of 1.
     */
    double getTiltCost()
    {
        return tiltCost;
    }

    /**
     * Get the most length for a meter in a straight line.
     * 
     * @return The length, in meters.
     */
    double getDetour()
    {
        return detour;
    }

    /**
     * Get the most turns.
     * 
     * @return The turns, in radians for a kilometer.
     */
    double getTurns()
    {
        return turns;
    }

    /**
     * The slopes of a level, in meters per meter.
     * 
     * @param steepest The steepest slope of a step.
     * @param liked The slope it looks for.
     * @param ground The steepest ground under it: an easy run is not cut across a wall.
     */
    record Slopes(double steepest, double liked, double ground)
    {
        // Values only.
    }
}
