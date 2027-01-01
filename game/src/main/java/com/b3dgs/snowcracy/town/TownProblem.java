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
package com.b3dgs.snowcracy.town;

/**
 * Why something cannot be done in the town.
 */
public enum TownProblem
{
    /** It can. */
    NONE(null),
    /** It is out of the ground of the town. */
    OUTSIDE("town.outside"),
    /** Something is already there. */
    OCCUPIED("town.occupied"),
    /** No road goes there. */
    NO_ROAD("town.no_road"),
    /** Its cost is more than the money left. */
    MONEY("town.no_money"),
    /** It would cut a road or a building from the valley. */
    CUTS("town.cuts"),
    /** It is there from the start and stays. */
    LANDMARK("town.landmark"),
    /** It is built: it can be removed only in the works season. */
    BUILT("town.built"),
    /** Groomers are in it: they have to be sold, or to have another garage. */
    GROOMERS("town.groomers_in"),
    /** No garage has a place for one more groomer. */
    NO_GARAGE("town.groomers_full");

    /** The key of its text. */
    private final String key;

    /**
     * Create a problem.
     * 
     * @param key The key of its text in the strings files.
     */
    TownProblem(String key)
    {
        this.key = key;
    }

    /**
     * Get the key of its text.
     * 
     * @return The key in the strings files, <code>null</code> without any problem.
     */
    public String getKey()
    {
        return key;
    }
}
