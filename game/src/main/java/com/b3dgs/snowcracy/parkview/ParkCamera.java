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
package com.b3dgs.snowcracy.parkview;

import com.b3dgs.snowcracy.isometric.IsometricCamera;
import com.b3dgs.snowcracy.snowpark.ParkPlan;
import com.b3dgs.snowcracy.town.Cell;

/**
 * How the snowpark is seen. A cell is the one of the town on a slope: its columns go down to the right, steeper than
 * its rows go up to the right.
 */
public final class ParkCamera extends IsometricCamera
{
    /** The width of a cell in the picture files, in pixels. */
    static final int FULL = 128;
    /** The width of a cell is a multiple of it, in pixels. */
    static final int STEP = 8;
    /** The smallest width of a cell, in pixels: the whole park is seen on a phone too. */
    private static final int LEAST = 24;
    /** How far a column goes down, in parts of a cell. */
    static final int COLUMN = 3;
    /** How far a row goes up, in parts of a cell. */
    static final int ROW = 2;
    /** The height of a meter, in widths of a cell. */
    private static final double METER = 0.1225;
    /** The size of the whole park. */
    private static final Place MOST = new Place(36, 21);
    /** The middle of the park. */
    private static final Place MIDDLE = new Place((ParkPlan.COLUMNS + ParkPlan.ROWS) / 2.0 / 2,
                                                  (COLUMN * ParkPlan.COLUMNS - ROW * ParkPlan.ROWS) / 2.0 / STEP);
    /** How far above the middle it is looked at first: the panels hide the top of the frame. */
    private static final double ABOVE = -1.4;
    /** How far from the middle the view goes. */
    private static final Place FREE = new Place(15, 9);

    /**
     * Create the camera.
     */
    public ParkCamera()
    {
        super(new Scope(FULL, STEP, LEAST, MOST, MIDDLE, new Place(MIDDLE.x(), MIDDLE.y() + ABOVE), FREE));
    }

    /**
     * Get the column of a corner of a cell.
     * 
     * @param tx The column of the cell.
     * @param ty Its row.
     * @return The column, in pixels.
     */
    int getX(int tx, int ty)
    {
        return getOriginX() + (tx + ty) * getCell() / 2;
    }

    /**
     * Get the line of a corner of a cell.
     * 
     * @param tx The column of the cell.
     * @param ty Its row.
     * @return The line, in pixels.
     */
    int getY(int tx, int ty)
    {
        return getOriginY() + (COLUMN * tx - ROW * ty) * getCell() / STEP;
    }

    /**
     * Get the column of a place.
     * 
     * @param x The place along the slope, in meters.
     * @param y The place across the slope, in meters.
     * @return The column, in pixels.
     */
    double getColumn(double x, double y)
    {
        return getOriginX() + (x + y) / ParkPlan.CELL * getCell() / 2;
    }

    /**
     * Get the line of a place.
     * 
     * @param x The place along the slope, in meters.
     * @param y The place across the slope, in meters.
     * @param height The height above the slope, in meters.
     * @return The line, in pixels.
     */
    double getLine(double x, double y, double height)
    {
        return getOriginY() + ((COLUMN * x - ROW * y) / ParkPlan.CELL / STEP - height * METER) * getCell();
    }

    /**
     * Get the cell at a point.
     * 
     * @param x The column of the point, in pixels.
     * @param y Its line, in pixels.
     * @return The cell, <code>null</code> out of the park.
     */
    public Cell getCell(double x, double y)
    {
        final double both = getAcross(x) * 2;
        final double column = (getDown(y) * STEP + ROW * both) / (COLUMN + ROW);
        final int tx = (int) Math.floor(column);
        final int ty = (int) Math.floor(both - column);
        return ParkPlan.isInside(tx, ty) ? new Cell(tx, ty) : null;
    }
}
