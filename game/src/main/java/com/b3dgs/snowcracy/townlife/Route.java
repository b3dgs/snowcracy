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
package com.b3dgs.snowcracy.townlife;

import java.util.Arrays;

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * A way through the streets, cell after cell, from a place outside of them to another one. A part of its length is a
 * cell that is crossed, from one side to the other.
 */
public final class Route
{
    /** Half a cell. */
    private static final double HALF = 0.5;
    /** How far in a dead end a turn goes, in cells. */
    private static final double ROUND = 0.42;

    /** The first number of cells that can be kept. */
    private static final int ROOM = 64;

    /** The columns of the cells, the first and the last ones outside of the streets. */
    private int[] columns = new int[ROOM];
    /** Their rows. */
    private int[] rows = new int[ROOM];
    /** The number of cells. */
    private int count;
    /** The index of the cell where to stop, 0 for none. */
    private int stop;
    /** Whether it comes from a building, and not from out of the town. */
    private boolean fromDoor;
    /** Whether it goes to a building. */
    private boolean toDoor;

    /**
     * Create a route that goes nowhere.
     */
    Route()
    {
        super();
    }

    /**
     * Start again.
     * 
     * @param door Whether it comes from a building.
     */
    void clear(boolean door)
    {
        count = 0;
        stop = 0;
        fromDoor = door;
        toDoor = false;
    }

    /**
     * Add a cell beside the last one.
     * 
     * @param tx The column.
     * @param ty The row.
     */
    void add(int tx, int ty)
    {
        if (count == columns.length)
        {
            columns = Arrays.copyOf(columns, count * 2);
            rows = Arrays.copyOf(rows, count * 2);
        }
        columns[count] = tx;
        rows[count] = ty;
        count++;
    }

    /**
     * Stop for a moment on the last cell.
     */
    void addStop()
    {
        stop = count - 1;
    }

    /**
     * End the route.
     * 
     * @param door Whether it goes in a building.
     */
    void end(boolean door)
    {
        toDoor = door;
    }

    /**
     * Get the length.
     * 
     * @return The cells to cross.
     */
    double getLength()
    {
        return Math.max(0, count - 2);
    }

    /**
     * Get where to stop.
     * 
     * @return The distance from the start, in cells, 0 for nowhere.
     */
    double getStop()
    {
        return stop > 0 ? stop - HALF : 0;
    }

    /**
     * Get the column of the cell at a place.
     * 
     * @param distance The distance from the start, in cells.
     * @return The column.
     */
    int getColumn(double distance)
    {
        return columns[getIndex(distance)];
    }

    /**
     * Get the row of the cell at a place.
     * 
     * @param distance The distance from the start, in cells.
     * @return The row.
     */
    int getRow(double distance)
    {
        return rows[getIndex(distance)];
    }

    /**
     * Tell whether the way turns on the cell at a place.
     * 
     * @param distance The distance from the start, in cells.
     * @return <code>true</code> if it does.
     */
    boolean isTurn(double distance)
    {
        final int index = getIndex(distance);
        return columns[index + 1] - columns[index] != columns[index] - columns[index - 1]
               || rows[index + 1] - rows[index] != rows[index] - rows[index - 1];
    }

    /**
     * Tell whether all the streets are still there.
     * 
     * @param streets The streets.
     * @return <code>false</code> if one is missing.
     */
    boolean isOn(Streets streets)
    {
        for (int i = 1; i < count - 1; i++)
        {
            if (!streets.isStreet(columns[i], rows[i]))
            {
                return false;
            }
        }
        return true;
    }

    /**
     * Find a place on the way.
     * 
     * @param distance The distance from the start, in cells.
     * @param side How far on the right of the middle of the street, in cells, less than 0 for the left.
     * @param spot Takes the place.
     */
    void locate(double distance, double side, Spot spot)
    {
        final int index = getIndex(distance);
        final double share = Maths.clamp(distance - (index - 1), 0, 1);
        final int inX = columns[index] - columns[index - 1];
        final int inY = rows[index] - rows[index - 1];
        final int outX = columns[index + 1] - columns[index];
        final int outY = rows[index + 1] - rows[index];
        final double first = index == 1 && fromDoor ? 0 : side;
        final double last = index == count - 2 && toDoor ? 0 : side;
        spot.x = columns[index] + HALF;
        spot.y = rows[index] + HALF;
        if (inX == -outX && inY == -outY)
        {
            turnBack(share, side, inX, inY, spot);
        }
        else
        {
            // From the middle of a side to the one of another, along a curve drawn toward where both ways cross.
            final double fromX = inY * first - inX * HALF;
            final double fromY = -inX * first - inY * HALF;
            final double toX = outY * last + outX * HALF;
            final double toY = -outX * last + outY * HALF;
            final boolean straight = inX == outX && inY == outY;
            final double midX = straight ? (fromX + toX) / 2 : inY * first + outY * last;
            final double midY = straight ? (fromY + toY) / 2 : -inX * first - outX * last;
            final double left = 1 - share;
            spot.x += left * left * fromX + 2 * left * share * midX + share * share * toX;
            spot.y += left * left * fromY + 2 * left * share * midY + share * share * toY;
            spot.towardX = left * (midX - fromX) + share * (toX - midX);
            spot.towardY = left * (midY - fromY) + share * (toY - midY);
        }
    }

    /**
     * Find a place where the way turns back, at the end of a street.
     * 
     * @param share The part of the cell passed, from 0 to 1.
     * @param side How far on the right of the middle of the street.
     * @param inX The columns of the way that comes.
     * @param inY The rows of the way that comes.
     * @param spot The middle of the cell, moved to the place.
     */
    private static void turnBack(double share, double side, int inX, int inY, Spot spot)
    {
        final double angle = Math.PI * share;
        final double along = ROUND * Maths.sin(angle) - HALF;
        final double across = side * Maths.cos(angle);
        spot.x += inX * along + inY * across;
        spot.y += inY * along - inX * across;
        final double ahead = ROUND * Maths.cos(angle);
        final double aside = -side * Maths.sin(angle);
        spot.towardX = inX * ahead + inY * aside;
        spot.towardY = inY * ahead - inX * aside;
    }

    /**
     * Get the cell at a place.
     * 
     * @param distance The distance from the start, in cells.
     * @return Its index.
     */
    private int getIndex(double distance)
    {
        return Maths.clamp((int) Math.floor(distance) + 1, 1, Math.max(1, count - 2));
    }
}
