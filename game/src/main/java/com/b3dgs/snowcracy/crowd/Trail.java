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
package com.b3dgs.snowcracy.crowd;

/**
 * The last places of a party, on the ground of the map. It tells the eye where somebody too fast to be followed goes.
 */
final class Trail
{
    /** The most places kept. */
    static final int MOST = 8;

    /** The columns, as the ones of {@link Spot}. */
    private final double[] columns = new double[MOST];
    /** The lines. */
    private final double[] lines = new double[MOST];
    /** The index of the oldest place. */
    private int first;
    /** The number of places. */
    private int count;

    /**
     * Create an empty trail.
     */
    Trail()
    {
        super();
    }

    /**
     * Forget the places.
     */
    void clear()
    {
        count = 0;
    }

    /**
     * Add a place: the oldest one is forgotten.
     * 
     * @param x The column.
     * @param y The line.
     */
    void add(double x, double y)
    {
        if (count == MOST)
        {
            first = (first + 1) % MOST;
            count--;
        }
        final int index = (first + count) % MOST;
        columns[index] = x;
        lines[index] = y;
        count++;
    }

    /**
     * Get the number of places.
     * 
     * @return The places.
     */
    int getCount()
    {
        return count;
    }

    /**
     * Get the column of a place.
     * 
     * @param index The index, the oldest place first.
     * @return The column.
     */
    double getX(int index)
    {
        return columns[(first + index) % MOST];
    }

    /**
     * Get the line of a place.
     * 
     * @param index The index, the oldest place first.
     * @return The line.
     */
    double getY(int index)
    {
        return lines[(first + index) % MOST];
    }
}
