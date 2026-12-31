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
package com.b3dgs.snowcracy.goals;

import java.util.Locale;

/**
 * What the resorts can achieve, each at several levels, in the order of the stamps of the picture.
 */
public enum Goal
{
    /** The length of the runs that are built, in kilometers. */
    RUNS,
    /** The height between the town and the highest station of a lift, in meters. */
    DROP,
    /** The levels of the runs that are built. */
    COLORS,
    /** The types of lifts that are built. */
    TYPES,
    /** The visitors of a winter. */
    VISITORS,
    /** The visitors of a day. */
    CROWD,
    /** What the visitors of a whole winter thought, in percent. */
    SATISFACTION,
    /** The days with an open run in a winter. */
    SEASON,
    /** What a year brought, without the works and the loans, in millions of Flakes. */
    PROFIT,
    /** The beds of the towns. */
    BEDS,
    /** The resorts of the player. */
    RESORTS,
    /** The winters that passed. */
    WINTERS;

    /**
     * Get its name in the files.
     * 
     * @return The name, in lower case.
     */
    String getMember()
    {
        return name().toLowerCase(Locale.ENGLISH);
    }

    /**
     * Get the key of its name.
     * 
     * @return The key.
     */
    public String getKey()
    {
        return "goal." + getMember();
    }

    /**
     * Get the key of its figures: how far it is, then what the next level needs.
     * 
     * @return The key.
     */
    public String getValueKey()
    {
        return getKey() + ".value";
    }
}
