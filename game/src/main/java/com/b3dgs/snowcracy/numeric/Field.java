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
package com.b3dgs.snowcracy.numeric;

/**
 * Grid laid on the ground. A place is given in sides of the ski area: <code>u</code> from 0 at the left to 1 at the
 * right, <code>v</code> from 0 at the front to 1 at the back, and more for what lies around it.
 * 
 * @param grid The values.
 * @param left The place <code>u</code> of the first column.
 * @param right The place <code>u</code> of the last column.
 * @param front The place <code>v</code> of the first row.
 * @param back The place <code>v</code> of the last row.
 */
public record Field(Grid grid, double left, double right, double front, double back)
{
    /**
     * Create the field of the ski area itself.
     * 
     * @param grid The values.
     * @return The field, from 0 to 1 both ways.
     */
    public static Field ofArea(Grid grid)
    {
        return new Field(grid, 0, 1, 0, 1);
    }

    /**
     * Create the field of other values at the same place.
     * 
     * @param values The values.
     * @return The field.
     */
    public Field with(Grid values)
    {
        return new Field(values, left, right, front, back);
    }

    /**
     * Get the value at a place.
     * 
     * @param u The place from left to right.
     * @param v The place from front to back.
     * @return The value.
     */
    public double get(double u, double v)
    {
        return grid.sample(getColumn(u), getRow(v));
    }

    /**
     * Get the value at a place, without a fold on the lines of the grid.
     * 
     * @param u The place from left to right.
     * @param v The place from front to back.
     * @return The value.
     */
    public double getSmooth(double u, double v)
    {
        return grid.sampleSmooth(getColumn(u), getRow(v));
    }

    /**
     * Get the column at a place.
     * 
     * @param u The place from left to right.
     * @return The column, between two of them in most cases.
     */
    public double getColumn(double u)
    {
        return (u - left) / (right - left) * (grid.getWidth() - 1);
    }

    /**
     * Get the row at a place.
     * 
     * @param v The place from front to back.
     * @return The row, between two of them in most cases.
     */
    public double getRow(double v)
    {
        return (v - front) / (back - front) * (grid.getHeight() - 1);
    }

    /**
     * Get the place of a column.
     * 
     * @param column The column.
     * @return The place from left to right.
     */
    public double getU(int column)
    {
        return left + (right - left) * column / (grid.getWidth() - 1.0);
    }

    /**
     * Get the place of a row.
     * 
     * @param row The row.
     * @return The place from front to back.
     */
    public double getV(int row)
    {
        return front + (back - front) * row / (grid.getHeight() - 1.0);
    }

    /**
     * Get the width of a cell.
     * 
     * @return The distance between two columns, in sides of the ski area.
     */
    public double getCellWidth()
    {
        return (right - left) / (grid.getWidth() - 1);
    }

    /**
     * Get the depth of a cell.
     * 
     * @return The distance between two rows, in sides of the ski area.
     */
    public double getCellDepth()
    {
        return (back - front) / (grid.getHeight() - 1);
    }
}
