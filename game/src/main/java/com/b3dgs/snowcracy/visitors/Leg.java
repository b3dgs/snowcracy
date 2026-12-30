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
package com.b3dgs.snowcracy.visitors;

import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.Path;

/**
 * A part of the way of a skier, without choice: a ride on a lift, or a run down to the next place where runs meet.
 * 
 * @param kind What it is.
 * @param index The index of the lift or of the run.
 * @param from The node where it starts.
 * @param to The node where it ends.
 * @param path The line of the run, <code>null</code> for a lift.
 * @param first The first point of the line.
 * @param last The last point of the line.
 * @param length The length, in meters.
 * @param grade The grade the player gave to the run, <code>null</code> for a lift.
 * @param real The grade the run really has, <code>null</code> for a lift.
 */
public record Leg(Kind kind, int index, int from, int to, Path path, int first, int last, double length, Grade grade,
                  Grade real)
{
    /**
     * Create a ride.
     * 
     * @param kind What it is.
     * @param index The index of the lift.
     * @param from The station where it starts.
     * @param to The station where it ends.
     * @param length The length, in meters.
     */
    Leg(Kind kind, int index, int from, int to, double length)
    {
        this(kind, index, from, to, null, 0, 0, length, null, null);
    }

    /**
     * Tell whether it goes down a run.
     * 
     * @return <code>true</code> if it does, <code>false</code> for a ride.
     */
    public boolean isRun()
    {
        return kind == Kind.RUN;
    }

    /**
     * Tell whether it goes down in a cabin.
     * 
     * @return <code>true</code> if it does.
     */
    public boolean isRideDown()
    {
        return kind == Kind.DOWN || kind == Kind.DOWN_LOWER || kind == Kind.DOWN_UPPER;
    }

    /**
     * Tell whether another leg goes along the same way, even when the nodes have other numbers.
     * 
     * @param other The other leg.
     * @return <code>true</code> if it does.
     */
    public boolean isAlong(Leg other)
    {
        if (kind != other.kind || path != other.path)
        {
            return false;
        }
        return isRun() ? first == other.first && last == other.last
                       : index == other.index && Double.compare(length, other.length) == 0;
    }

    /**
     * What a leg is.
     */
    public enum Kind
    {
        /** A part of a run. */
        RUN,
        /** A ride from the bottom to the top. */
        RIDE,
        /** A ride from the bottom to the mid station. */
        LOWER,
        /** A ride from the mid station to the top. */
        UPPER,
        /** A ride down in a cabin, from the top to the bottom. */
        DOWN,
        /** A ride down in a cabin, from the mid station to the bottom. */
        DOWN_LOWER,
        /** A ride down in a cabin, from the top to the mid station. */
        DOWN_UPPER
    }
}
