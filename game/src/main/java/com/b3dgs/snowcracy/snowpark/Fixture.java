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
package com.b3dgs.snowcracy.snowpark;

/**
 * A feature at its place in the park.
 * 
 * @param feature What it is.
 * @param tx Its first column, the highest one on the slope.
 * @param ty Its first row.
 */
public record Fixture(Feature feature, int tx, int ty)
{
    /** The columns left free before a feature, to come straight on it. */
    public static final int RUN_IN = 2;

    /**
     * Get the column after its last one.
     * 
     * @return The column.
     */
    public int getEndX()
    {
        return tx + feature.getColumns();
    }

    /**
     * Get the row after its last one.
     * 
     * @return The row.
     */
    public int getEndY()
    {
        return ty + feature.getRows();
    }

    /**
     * Tell whether it covers a cell.
     * 
     * @param column The column.
     * @param row The row.
     * @return <code>true</code> if it does.
     */
    public boolean isOn(int column, int row)
    {
        return column >= tx && column < getEndX() && row >= ty && row < getEndY();
    }

    /**
     * Tell whether another one covers a part of the same cells.
     * 
     * @param other The other one.
     * @return <code>true</code> if it does.
     */
    boolean isOver(Fixture other)
    {
        return isBeside(other) && tx < other.getEndX() && other.tx < getEndX();
    }

    /**
     * Tell whether another one, before or after it, leaves no room to come straight on the second one.
     * 
     * @param other The other one.
     * @return <code>true</code> if they are too near.
     */
    boolean isNear(Fixture other)
    {
        return isBeside(other) && tx - RUN_IN < other.getEndX() && other.tx - RUN_IN < getEndX();
    }

    /**
     * Tell whether another one is on some of the same rows.
     * 
     * @param other The other one.
     * @return <code>true</code> if it is.
     */
    private boolean isBeside(Fixture other)
    {
        return ty < other.getEndY() && other.ty < getEndY();
    }
}
