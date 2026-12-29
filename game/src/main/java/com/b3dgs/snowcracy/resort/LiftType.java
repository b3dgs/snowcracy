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

/**
 * The kinds of lifts, from the smallest to the largest.
 */
public enum LiftType
{
    /** Pulls the skiers on the snow. */
    DRAG("lift.drag"),
    /** Carries the skiers on chairs. */
    CHAIR("lift.chair"),
    /** Carries the skiers on chairs, slowed at the stations. */
    EXPRESS("lift.express"),
    /** Carries the skiers in cabins. */
    GONDOLA("lift.gondola");

    /** The rise of a gondola from the town, in meters. */
    private static final double HIGH = 330;
    /** The rise of an express chairlift, in meters. */
    private static final double VERY_HIGH = 450;
    /** The length of an express chairlift, in meters. */
    private static final double LONG = 1500;
    /** The length of a chairlift, in meters. */
    private static final double SHORT = 750;

    /** The key of its text. */
    private final String key;

    /**
     * Create the kind.
     * 
     * @param key The key of its text.
     */
    LiftType(String key)
    {
        this.key = key;
    }

    /**
     * Get the type that suits a lift.
     * 
     * @param length The length of the cable, in meters.
     * @param rise The rise, in meters.
     * @param fromTown Whether it starts in the town.
     * @return The type.
     */
    static LiftType of(double length, double rise, boolean fromTown)
    {
        final LiftType type;
        if (fromTown && rise > HIGH)
        {
            type = GONDOLA;
        }
        else if (length > LONG || rise > VERY_HIGH)
        {
            type = EXPRESS;
        }
        else
        {
            type = length > SHORT ? CHAIR : DRAG;
        }
        return type;
    }

    /**
     * Get the key of its text.
     * 
     * @return The key in the strings files.
     */
    public String getKey()
    {
        return key;
    }
}
