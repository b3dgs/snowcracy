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
package com.b3dgs.snowcracy.terrain;

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * A high plain cut in a face, or the floor of a bowl.
 * 
 * @param place Its middle and its reach.
 * @param height The height of its middle over the valley, in shares of the highest summit.
 * @param tilt How much it climbs from front to back, in meters per meter.
 * @param strength How much of the ground follows it in its middle, from 0 to 1.
 * @param edge Where the ground follows it, 1 on its limit: the closer to 1, the steeper the wall under it.
 */
record Shelf(Oval place, double height, double tilt, double strength, double edge)
{
    /**
     * Level the ground.
     * 
     * @param u The place from left to right.
     * @param v The place from front to back.
     * @param ground The height of the ground over the valley, in meters.
     * @param rise The height of the highest summit over the valley, in meters.
     * @return The height, in meters.
     */
    double level(double u, double v, double ground, double rise)
    {
        final double share = strength * Maths.smooth(1, edge, place.getDistance(u, v));
        return Maths.mix(ground, height * rise + tilt * (v - place.v()) * Terrain.SIZE, share);
    }
}
