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

/**
 * Where the snow ends on the ground: the altitude over which each side is white, in meters.
 * 
 * @param north The altitude on the sides that look at the north.
 * @param east The altitude on the sides that look at the east.
 * @param south The altitude on the sides that look at the south.
 * @param west The altitude on the sides that look at the west.
 */
public record SnowLines(double north, double east, double south, double west)
{
    /** Snow everywhere. */
    public static final SnowLines WHITE = new SnowLines(-10_000, -10_000, -10_000, -10_000);
    /** The change that is seen on the map, in meters. */
    private static final double SEEN = 15;

    /**
     * Tell whether the map changes with other lines.
     * 
     * @param other The other lines.
     * @return <code>true</code> if the change is seen.
     */
    public boolean isFar(SnowLines other)
    {
        return Math.abs(north - other.north) > SEEN
               || Math.abs(east - other.east) > SEEN
               || Math.abs(south - other.south) > SEEN
               || Math.abs(west - other.west) > SEEN;
    }

    /**
     * Get the altitude on a side between two of them.
     * 
     * @param northward How much the side looks at the north, from -1 to 1.
     * @param eastward How much the side looks at the east, from -1 to 1. Both are 0 on flat ground.
     * @return The altitude, in meters.
     */
    public double get(double northward, double eastward)
    {
        final double flat = (north + east + south + west) / 4;
        final double first = northward * northward;
        final double second = eastward * eastward;
        return flat * (1 - first - second)
               + (northward > 0 ? north : south) * first
               + (eastward > 0 ? east : west) * second;
    }
}
