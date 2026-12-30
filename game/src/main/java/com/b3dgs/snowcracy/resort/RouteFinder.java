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

import java.util.List;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.numeric.MinHeap;
import com.b3dgs.snowcracy.numeric.Pause;

/**
 * Finds the cheapest way between two cells.
 */
final class RouteFinder
{
    /** No cell. */
    static final int NONE = -1;
    /** Weight of the distance left: over 1, the search goes straighter to its end. */
    private static final double DISTANCE_WEIGHT = 1.15;
    /** Cost of a meter on a way already built: new ways join it. */
    private static final double SHORTCUT_COST = 0.75;
    /** Cells visited between two looks at the clock. */
    private static final int BATCH = 128;

    /** Cuts the searches into slices. */
    private final Pause pause;
    /** The steps tried from a cell. */
    private final List<Move> moves = Move.createAll();
    /** The cost to reach each cell. */
    private final float[] costs = new float[Survey.COUNT];
    /** The cell before each one. */
    private final int[] previous = new int[Survey.COUNT];
    /** The search that reached each cell last. */
    private final int[] searches = new int[Survey.COUNT];
    /** The cells to continue from, the most promising first. */
    private final MinHeap heap = new MinHeap();
    /** The number of the current search. */
    private int search;

    /**
     * Create the finder.
     * 
     * @param pause Cuts the searches into slices.
     */
    RouteFinder(Pause pause)
    {
        super();
        this.pause = pause;
    }

    /**
     * Find the cheapest way.
     * 
     * @param from The first cell.
     * @param to The last cell.
     * @param rule What the way costs.
     * @return The cells of the way, both ends included, empty without a way.
     */
    int[] find(int from, int to, StepRule rule)
    {
        search++;
        heap.clear();
        reach(from, NONE, 0, to);
        for (int tries = rule.getLimit(); tries > 0 && !heap.isEmpty(); tries--)
        {
            pause.take(tries, BATCH);
            final int cell = heap.pop();
            if (cell == to)
            {
                return getWay(to);
            }
            expand(cell, to, rule);
        }
        return new int[0];
    }

    /**
     * Continue the way from a cell.
     * 
     * @param cell The cell.
     * @param to The last cell of the way.
     * @param rule What the way costs.
     */
    private void expand(int cell, int to, StepRule rule)
    {
        final double cost = costs[cell];
        final int shortcut = rule.getShortcut(cell);
        if (shortcut != NONE)
        {
            reach(shortcut, cell, cost + SHORTCUT_COST * Survey.getDistance(cell, shortcut), to);
        }
        final int column = cell % Survey.SIDE;
        final int row = cell / Survey.SIDE;
        for (final Move move : moves)
        {
            final int nextColumn = column + move.x();
            final int nextRow = row + move.y();
            if (Math.min(nextColumn, nextRow) >= 1 && Math.max(nextColumn, nextRow) < Survey.SIDE - 1)
            {
                final int next = nextRow * Survey.SIDE + nextColumn;
                final int middle = (row + nextRow) / 2 * Survey.SIDE + (column + nextColumn) / 2;
                step(cell, next, to, rule.isBlocked(middle) ? StepRule.FORBIDDEN : getCost(cell, move, next, to, rule));
            }
        }
    }

    /**
     * Get the cost of a step. The last cell may be reached even when it is blocked.
     * 
     * @param cell The cell it leaves.
     * @param move The step.
     * @param next The cell it reaches.
     * @param to The last cell of the way.
     * @param rule What the way costs.
     * @return The cost of the step, or {@link StepRule#FORBIDDEN}.
     */
    private static double getCost(int cell, Move move, int next, int to, StepRule rule)
    {
        if (next != to && rule.isBlocked(next))
        {
            return StepRule.FORBIDDEN;
        }
        return rule.getCost(cell, move, next) * move.length();
    }

    /**
     * Do a step if it is allowed.
     * 
     * @param cell The cell it leaves.
     * @param next The cell it reaches.
     * @param to The last cell of the way.
     * @param cost The cost of the step, under 0 when it is not allowed.
     */
    private void step(int cell, int next, int to, double cost)
    {
        if (cost >= 0)
        {
            reach(next, cell, costs[cell] + cost, to);
        }
    }

    /**
     * Reach a cell, unless a cheaper way did.
     * 
     * @param cell The cell.
     * @param from The cell before it.
     * @param cost The cost to reach it.
     * @param to The last cell of the way.
     */
    private void reach(int cell, int from, double cost, int to)
    {
        final float total = Maths.round(cost);
        if (searches[cell] != search || total < costs[cell])
        {
            searches[cell] = search;
            costs[cell] = total;
            previous[cell] = from;
            heap.push(Maths.round(total + DISTANCE_WEIGHT * Survey.getDistance(cell, to)), cell);
        }
    }

    /**
     * Get the cells of the way found.
     * 
     * @param to The last cell.
     * @return The cells from the first one.
     */
    private int[] getWay(int to)
    {
        int count = 0;
        for (int cell = to; cell != NONE; cell = previous[cell])
        {
            count++;
        }
        final int[] way = new int[count];
        for (int cell = to; cell != NONE; cell = previous[cell])
        {
            count--;
            way[count] = cell;
        }
        return way;
    }
}
