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
package com.b3dgs.snowcracy.townview;

import com.b3dgs.snowcracy.isometric.IsometricCamera;
import com.b3dgs.snowcracy.town.Cell;
import com.b3dgs.snowcracy.town.TownGround;

/**
 * How the town is seen. A cell is a diamond twice as wide as high: its columns go down to the right, its rows up to
 * the right. The places are counted in half cells, across (the column and the row added) and down (the column without
 * the row).
 */
public final class TownCamera extends IsometricCamera
{
    /** The smallest width of a cell, in pixels. */
    private static final int LEAST = 40;
    /** The width of a cell in the picture files, in pixels. */
    static final int FULL = 192;
    /** The width of a cell is a multiple of it, in pixels. */
    private static final int STEP = 4;
    /** The cells across the whole town, and from top to bottom in widths of a cell. */
    private static final Place MOST = new Place(21, 11.5);
    /** The middle of the town. */
    private static final Place MIDDLE = new Place(TownGround.SIZE / 2.0, 0);
    /** How far beside the middle the town is looked at first: a card is over its right side. */
    private static final double BESIDE = 2.5;
    /** How far from the middle the view goes. */
    private static final Place FREE = new Place(11, 5);
    /** The half cells in the width of a cell, from top to bottom. */
    private static final double QUARTER = 4;

    /**
     * Create the camera.
     */
    public TownCamera()
    {
        super(new Scope(FULL, STEP, LEAST, MOST, MIDDLE, new Place(MIDDLE.x() + BESIDE, 0), FREE));
    }

    /**
     * Get the column of a place.
     * 
     * @param u The place across, in half cells.
     * @return The column, in pixels.
     */
    int getX(int u)
    {
        return getOriginX() + u * getCell() / 2;
    }

    /**
     * Get the line of a place.
     * 
     * @param v The place down, in half cells.
     * @return The line, in pixels.
     */
    int getY(int v)
    {
        return getOriginY() + v * getCell() / STEP;
    }

    /**
     * Get the cell at a point.
     * 
     * @param x The column of the point, in pixels.
     * @param y Its line, in pixels.
     * @return The cell, <code>null</code> out of the ground.
     */
    public Cell getCell(double x, double y)
    {
        final double u = getAcross(x) * 2;
        final double v = getDown(y) * QUARTER;
        final int tx = (int) Math.floor((u + v) / 2);
        final int ty = (int) Math.floor((u - v) / 2);
        return TownGround.isInside(tx, ty) ? new Cell(tx, ty) : null;
    }
}
