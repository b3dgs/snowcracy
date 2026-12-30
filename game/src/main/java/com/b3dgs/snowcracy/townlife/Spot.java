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

/**
 * A place in the town and the way it looks, used again and again so that nothing is created in a frame.
 */
public final class Spot
{
    /** The column, with its part of a cell. */
    double x;
    /** The row, with its part of a cell. */
    double y;
    /** How much it goes along the columns. */
    double towardX;
    /** How much it goes along the rows. */
    double towardY;

    /**
     * Create a place.
     */
    public Spot()
    {
        super();
    }

    /**
     * Set the place.
     * 
     * @param column The column, with its part of a cell.
     * @param row The row, with its part of a cell.
     */
    public void set(double column, double row)
    {
        x = column;
        y = row;
    }

    /**
     * Get the column.
     * 
     * @return The column, with its part of a cell.
     */
    public double getX()
    {
        return x;
    }

    /**
     * Get the row.
     * 
     * @return The row, with its part of a cell.
     */
    public double getY()
    {
        return y;
    }

    /**
     * Get how much it goes along the columns.
     * 
     * @return Any amount, to be compared with the other one.
     */
    public double getTowardX()
    {
        return towardX;
    }

    /**
     * Get how much it goes along the rows.
     * 
     * @return Any amount, to be compared with the other one.
     */
    public double getTowardY()
    {
        return towardY;
    }
}
