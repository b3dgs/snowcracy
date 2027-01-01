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

/**
 * How crowded a place is: a run, a lift or the snowpark.
 */
public enum Crowding
{
    /** Nobody is there. */
    NONE("crowding.none"),
    /** A third of the people it suits, or fewer. */
    QUIET("crowding.quiet"),
    /** Two thirds of them, or fewer. */
    MODERATE("crowding.moderate"),
    /** Up to all of them. */
    BUSY("crowding.busy"),
    /** Too many people. */
    CROWDED("crowding.crowded");

    /** The levels for a place that is not too crowded. */
    private static final int PARTS = 3;

    /** The key of its name in the strings files. */
    private final String key;

    /**
     * Create a level.
     * 
     * @param key The key of its name in the strings files.
     */
    Crowding(String key)
    {
        this.key = key;
    }

    /**
     * Get how crowded a place is.
     * 
     * @param load Its people against those it suits, 1 when it is just full.
     * @return The level.
     */
    public static Crowding of(double load)
    {
        if (load <= 0)
        {
            return NONE;
        }
        return load > 1 ? CROWDED : values()[Math.max(1, (int) Math.ceil(load * PARTS))];
    }

    /**
     * Get the key of its name.
     * 
     * @return The key in the strings files.
     */
    public String getKey()
    {
        return key;
    }
}
