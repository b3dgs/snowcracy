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

import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * The ground of a building.
 * 
 * @param kind What is built.
 * @param place Where it is.
 * @param size Its size against an average one.
 * @param shape A random share for its shape, from 0 to 1.
 * @param look A random share for its colors, from 0 to 1.
 * @param beds The beds of the town from which it is there, 0 for one that is always there.
 */
record Plot(Building.Kind kind, Place place, double size, double shape, double look, int beds)
{
    /**
     * Create the ground of a building that is always there.
     * 
     * @param kind What is built.
     * @param place Where it is.
     * @param size Its size against an average one.
     * @param shape A random share for its shape, from 0 to 1.
     * @param look A random share for its colors, from 0 to 1.
     */
    Plot(Building.Kind kind, Place place, double size, double shape, double look)
    {
        this(kind, place, size, shape, look, 0);
    }

    /**
     * Get the same ground, for a building that comes with the town.
     * 
     * @param from The beds of the town from which it is there.
     * @return The ground.
     */
    Plot from(int from)
    {
        return new Plot(kind, place, size, shape, look, from);
    }

    /**
     * Tell whether it is near a place.
     * 
     * @param other The place.
     * @param width The most distance from left to right, in sides of the area.
     * @param depth The most distance from front to back, in sides of the area.
     * @return <code>true</code> if it is.
     */
    boolean isNear(Place other, double width, double depth)
    {
        return Math.abs(place.u() - other.u()) < width && Math.abs(place.v() - other.v()) < depth;
    }

    /**
     * Get what is built.
     * 
     * @return The building.
     */
    Building getBuilding()
    {
        return new Building(kind, place.u() * Terrain.SIZE, place.v() * Terrain.SIZE, size, shape, look, beds);
    }
}
