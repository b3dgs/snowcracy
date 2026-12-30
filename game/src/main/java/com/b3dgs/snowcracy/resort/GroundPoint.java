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

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * A point of the ground of the area.
 * 
 * @param x The place from left to right, in meters.
 * @param y The place from front to back, in meters.
 */
public record GroundPoint(double x, double y)
{
    /** The distance under which two points are the same, in meters. */
    private static final double SAME = 1;

    /**
     * Get the distance to another point, seen from above.
     * 
     * @param other The other point.
     * @return The distance, in meters.
     */
    public double getDistance(GroundPoint other)
    {
        return Maths.length(x - other.x, y - other.y);
    }

    /**
     * Get a point of the line to another one.
     * 
     * @param other The other point.
     * @param share The share of the line, from 0 for this one to 1 for the other.
     * @return The point.
     */
    public GroundPoint mix(GroundPoint other, double share)
    {
        return new GroundPoint(Maths.mix(x, other.x, share), Maths.mix(y, other.y, share));
    }

    /**
     * Tell whether another point is the same place.
     * 
     * @param other The other point.
     * @return <code>true</code> if it is.
     */
    public boolean isSame(GroundPoint other)
    {
        return getDistance(other) < SAME;
    }

    /**
     * Get the place.
     * 
     * @return The place, in sides of the area.
     */
    Place toPlace()
    {
        return new Place(x / Terrain.SIZE, y / Terrain.SIZE);
    }

    /**
     * Get the cell of the survey under the point.
     * 
     * @return The cell.
     */
    int toCell()
    {
        return Survey.getCell(x / Terrain.SIZE, y / Terrain.SIZE);
    }
}
