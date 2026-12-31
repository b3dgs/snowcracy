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
package com.b3dgs.snowcracy.traffic;

/**
 * A vehicle on the road.
 */
final class Vehicle
{
    /** What it is: the row of its picture. */
    int row;
    /** Whether it goes up. */
    boolean up;
    /** How far it is from the edge of the map, in meters. */
    double distance;
    /** Where it leaves the road, in meters. */
    double end;

    /**
     * Create a vehicle.
     */
    Vehicle()
    {
        super();
    }

    /**
     * Tell whether it left the road.
     * 
     * @return <code>true</code> if it did.
     */
    boolean isOver()
    {
        return up ? distance >= end : distance <= end;
    }
}
