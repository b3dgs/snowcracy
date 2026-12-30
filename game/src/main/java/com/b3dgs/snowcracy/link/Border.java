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
package com.b3dgs.snowcracy.link;

import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Station;
import com.b3dgs.snowcracy.terrain.Ridge;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * What is between the first resort and a neighbor: it tells the place of a point on the ground of the other one.
 * 
 * @param first The ground of the first resort.
 * @param other The ground of the neighbor.
 */
public record Border(Terrain first, Terrain other)
{
    /** The parts of a line in which the ridge is searched. */
    private static final int PARTS = 64;

    /**
     * Get the place of a point of the neighbor on the ground of the first resort.
     * 
     * @param point The place.
     * @return The place, beyond the border.
     */
    GroundPoint toFirst(GroundPoint point)
    {
        final double u = point.x() / Terrain.SIZE;
        final double v = point.y() / Terrain.SIZE;
        return other.isOpposite() ? turn(u, v) : create(other.getFold().getFirstU(u, v), v);
    }

    /**
     * Get the place of a point of the first resort on the ground of the neighbor.
     * 
     * @param point The place.
     * @return The place.
     */
    public GroundPoint toOther(GroundPoint point)
    {
        final double u = point.x() / Terrain.SIZE;
        final double v = point.y() / Terrain.SIZE;
        return other.isOpposite() ? turn(u, v) : create(other.getFold().getNewU(u, v), v);
    }

    /**
     * Create a station.
     * 
     * @param point The place, on the ground of the first resort.
     * @return The station, on the ground of its side.
     */
    Station createStation(GroundPoint point)
    {
        return new Station(point.x(), point.y(), getAltitude(point));
    }

    /**
     * Get the altitude of a point, on the ground of its side.
     * 
     * @param point The place, on the ground of the first resort.
     * @return The altitude, in meters.
     */
    double getAltitude(GroundPoint point)
    {
        final boolean beyond = isBeyond(point);
        final GroundPoint place = beyond ? toOther(point) : point;
        return (beyond ? other : first).getAltitude(place.x() / Terrain.SIZE, place.y() / Terrain.SIZE);
    }

    /**
     * Find where a line goes over the ridge.
     * 
     * @param from Its start, in the first resort.
     * @param to Its end, beyond the ridge.
     * @return The place, <code>null</code> if there is no ridge between.
     */
    GroundPoint findRidge(GroundPoint from, GroundPoint to)
    {
        GroundPoint found = null;
        for (int i = 1; other.isOpposite() && found == null && i < PARTS; i++)
        {
            final GroundPoint point = from.mix(to, i / (double) PARTS);
            found = isBeyond(point) ? point : null;
        }
        return found;
    }

    /**
     * Tell whether a point is on the side of the neighbor.
     * 
     * @param point The place, on the ground of the first resort.
     * @return <code>true</code> if it is.
     */
    private boolean isBeyond(GroundPoint point)
    {
        final double u = point.x() / Terrain.SIZE;
        final double v = point.y() / Terrain.SIZE;
        return other.isOpposite() ? v > first.getCrestV(u)
                                  : other.getFold().getInside(other.getFold().getNewU(u, v), v) > 0;
    }

    /**
     * Get the place of a point seen from the other side of the ridge.
     * 
     * @param u The place from left to right.
     * @param v The place from front to back.
     * @return The place.
     */
    private static GroundPoint turn(double u, double v)
    {
        return create(Ridge.getOtherU(u), Ridge.getOtherV(v));
    }

    /**
     * Create a point.
     * 
     * @param u The place from left to right.
     * @param v The place from front to back.
     * @return The point.
     */
    private static GroundPoint create(double u, double v)
    {
        return new GroundPoint(u * Terrain.SIZE, v * Terrain.SIZE);
    }
}
