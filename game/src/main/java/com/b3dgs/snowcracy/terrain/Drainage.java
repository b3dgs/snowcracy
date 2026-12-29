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
package com.b3dgs.snowcracy.terrain;

import java.util.Arrays;

import com.b3dgs.snowcracy.numeric.MinHeap;
import com.b3dgs.snowcracy.numeric.Pause;

/**
 * The way the water runs down a grid: the cell each one flows to, and the ground it drains.
 */
final class Drainage
{
    /** Distance to a cell in diagonal, in cells. */
    private static final float DIAGONAL = (float) Math.sqrt(2);
    /** Height a hollow is filled to over its outlet, in meters, so that its water leaves. */
    private static final double FILL = 0.02;
    /** Cells computed between two looks at the clock. */
    private static final int BATCH = 1024;
    /** The distance to each neighbor, in cells. */
    private static final float[] STEPS =
    {
        1, 1, 1, 1, DIAGONAL, DIAGONAL, DIAGONAL, DIAGONAL
    };

    /** The number of columns. */
    private final int width;
    /** The step in the values to each neighbor. */
    private final int[] neighbors;
    /** The cells where the water leaves the grid. */
    private final boolean[] outlets;
    /** Cuts the computation into slices. */
    private final Pause pause;
    /** The cells from the outlets up. */
    private final int[] order;
    /** The cell each one flows to. */
    private final int[] receivers;
    /** The distance to the cell each one flows to, in cells. */
    private final float[] distances;
    /** The cells drained by each one, itself included. */
    private final float[] areas;
    /** The cells already reached. */
    private final boolean[] reached;
    /** The cells to climb from, the lowest first. */
    private final MinHeap heap = new MinHeap();
    /** The number of ordered cells. */
    private int count;

    /**
     * Create the drainage.
     * 
     * @param width The number of columns.
     * @param outlets The cells where the water leaves the grid.
     * @param pause Cuts the computation into slices.
     */
    Drainage(int width, boolean[] outlets, Pause pause)
    {
        super();
        this.width = width;
        this.outlets = outlets;
        this.pause = pause;
        neighbors = new int[]
        {
            1, -1, width, -width, width + 1, width - 1, -width + 1, -width - 1
        };
        final int size = outlets.length;
        order = new int[size];
        receivers = new int[size];
        distances = new float[size];
        areas = new float[size];
        reached = new boolean[size];
    }

    /**
     * Find the way of the water again, filling the hollows, then the ground each cell drains.
     * 
     * @param heights The heights, those of the hollows raised.
     */
    void update(float[] heights)
    {
        climb(heights);
        for (int i = 0; i < heights.length; i++)
        {
            pause.take(i, BATCH);
            if (!outlets[i])
            {
                steepen(heights, i);
            }
        }
        Arrays.fill(areas, 1);
        for (int i = count - 1; i >= 0; i--)
        {
            final int cell = order[i];
            if (!outlets[cell])
            {
                areas[receivers[cell]] += areas[cell];
            }
        }
    }

    /**
     * Get the number of ordered cells.
     * 
     * @return The count.
     */
    int getCount()
    {
        return count;
    }

    /**
     * Get a cell in the order from the outlets up.
     * 
     * @param rank The rank.
     * @return The cell.
     */
    int getCell(int rank)
    {
        return order[rank];
    }

    /**
     * Tell whether the water leaves the grid by a cell.
     * 
     * @param cell The cell.
     * @return <code>true</code> if it leaves there.
     */
    boolean isOutlet(int cell)
    {
        return outlets[cell];
    }

    /**
     * Get the cell another one flows to.
     * 
     * @param cell The cell.
     * @return The next cell down.
     */
    int getReceiver(int cell)
    {
        return receivers[cell];
    }

    /**
     * Get the distance to the cell another one flows to.
     * 
     * @param cell The cell.
     * @return The distance, in cells.
     */
    float getDistance(int cell)
    {
        return distances[cell];
    }

    /**
     * Get the ground a cell drains.
     * 
     * @param cell The cell.
     * @return The number of cells, itself included.
     */
    float getArea(int cell)
    {
        return areas[cell];
    }

    /**
     * Climb from the outlets, always from the lowest cell reached, so that each cell has a way down.
     * 
     * @param heights The heights, those of the hollows raised.
     */
    private void climb(float[] heights)
    {
        System.arraycopy(outlets, 0, reached, 0, reached.length);
        heap.clear();
        count = 0;
        for (int i = 0; i < heights.length; i++)
        {
            if (outlets[i])
            {
                receivers[i] = i;
                heap.push(heights[i], i);
            }
        }
        while (!heap.isEmpty())
        {
            pause.take(count, BATCH);
            final int cell = heap.pop();
            order[count] = cell;
            count++;
            for (int i = 0; i < neighbors.length; i++)
            {
                final int next = cell + neighbors[i];
                if (isInside(cell, next) && !reached[next])
                {
                    reached[next] = true;
                    receivers[next] = cell;
                    distances[next] = STEPS[i];
                    heights[next] = heights[next] > heights[cell] ? heights[next] : (float) (heights[cell] + FILL);
                    heap.push(heights[next], next);
                }
            }
        }
    }

    /**
     * Make a cell flow to its lowest side.
     * 
     * @param heights The heights.
     * @param cell The cell.
     */
    private void steepen(float[] heights, int cell)
    {
        double steepest = ((double) heights[cell] - heights[receivers[cell]]) / distances[cell];
        for (int i = 0; i < neighbors.length; i++)
        {
            final int next = cell + neighbors[i];
            if (isInside(cell, next))
            {
                final double slope = ((double) heights[cell] - heights[next]) / STEPS[i];
                if (slope > steepest)
                {
                    steepest = slope;
                    receivers[cell] = next;
                    distances[cell] = STEPS[i];
                }
            }
        }
    }

    /**
     * Tell whether a neighbor is in the grid.
     * 
     * @param cell The cell.
     * @param next The index of the neighbor.
     * @return <code>true</code> if it is in the grid.
     */
    private boolean isInside(int cell, int next)
    {
        return next >= 0 && next < order.length && Math.abs(next % width - cell % width) <= 1;
    }
}
