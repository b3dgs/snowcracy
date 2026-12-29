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
 * A place of the area, in sides of the area.
 * 
 * @param u The place from left to right.
 * @param v The place from front to back.
 */
record Place(double u, double v)
{
    /**
     * Get the distance to another place.
     * 
     * @param other The other place.
     * @return The distance, in meters.
     */
    double getDistance(Place other)
    {
        return Maths.length(u - other.u, v - other.v) * Terrain.SIZE;
    }

    /**
     * Get a place on the way to another one.
     * 
     * @param other The other place.
     * @param share The share of the way, from 0 to 1.
     * @return The place.
     */
    Place mix(Place other, double share)
    {
        return new Place(Maths.mix(u, other.u, share), Maths.mix(v, other.v, share));
    }
}
