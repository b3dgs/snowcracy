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

import java.util.ArrayList;
import java.util.List;

/**
 * Snow cannons of one model along a part of a run.
 * 
 * @param type Their model.
 * @param mode How much snow they make.
 * @param path The line of the run.
 * @param from The index of the first point of this line, at the top.
 * @param to The index of the last point of this line, the first one for a single cannon.
 */
public record CannonLine(CannonType type, CannonMode mode, Path path, int from, int to)
{
    /** The distance between a cannon and the middle of the run, in meters. */
    private static final double SIDE = 28;

    /**
     * Create cannons between two points of a run.
     * 
     * @param type Their model.
     * @param mode How much snow they make.
     * @param path The line of the run.
     * @param first The index of a point.
     * @param second The index of the other point, in any order.
     * @return The cannons.
     */
    static CannonLine create(CannonType type, CannonMode mode, Path path, int first, int second)
    {
        final int from = Math.min(first, second);
        return new CannonLine(type, mode, path, from, type.isLine() ? Math.max(first, second) : from);
    }

    /**
     * Get the length between the first cannon and the last one.
     * 
     * @return The length, in meters.
     */
    public double getLength()
    {
        return path.getDistance(to) - path.getDistance(from);
    }

    /**
     * Get the length of run they cover.
     * 
     * @return The length, in meters.
     */
    public double getReach()
    {
        return path.getDistance(getLast()) - path.getDistance(getFirst());
    }

    /**
     * Get the count of cannons.
     * 
     * @return The count, 1 at least.
     */
    public int getCount()
    {
        return type.isLine() ? 1 + (int) Math.round(getLength() / type.getFigures().spacing()) : 1;
    }

    /**
     * Get the first point of the run under their snow.
     * 
     * @return Its index.
     */
    public int getFirst()
    {
        return path.getIndex(path.getDistance(from) - type.getReach() / 2);
    }

    /**
     * Get the last point of the run under their snow.
     * 
     * @return Its index.
     */
    public int getLast()
    {
        return path.getIndex(path.getDistance(to) + type.getReach() / 2);
    }

    /**
     * Get the places of the cannons, on the side of the run.
     * 
     * @return The places, from the top.
     */
    public List<GroundPoint> getPlaces()
    {
        final List<GroundPoint> places = new ArrayList<>();
        final int count = getCount();
        final double start = path.getDistance(from);
        for (int i = 0; i < count; i++)
        {
            places.add(path.getSide(start + getLength() * i / Math.max(1, count - 1), SIDE));
        }
        return places;
    }

    /**
     * Get the same cannons in another mode.
     * 
     * @param other The mode.
     * @return The cannons.
     */
    public CannonLine with(CannonMode other)
    {
        return new CannonLine(type, other, path, from, to);
    }

    /**
     * Tell whether other cannons already do this work here: a line of cannons and a single machine can share a place.
     * 
     * @param other The other cannons.
     * @return <code>true</code> if they do.
     */
    boolean isOver(CannonLine other)
    {
        boolean over = false;
        if (path == other.path && type.isLine() == other.type.isLine())
        {
            final double gap = Math.max(path.getDistance(from), path.getDistance(other.from))
                               - Math.min(path.getDistance(to), path.getDistance(other.to));
            over = gap < Math.min(type.getReach(), other.type.getReach()) / 2;
        }
        return over;
    }
}
