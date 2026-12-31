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
package com.b3dgs.snowcracy.road;

import java.util.Locale;

/**
 * How the road to the resort is in the morning.
 */
public enum RoadState
{
    /** Nothing slows the cars. */
    CLEAR,
    /** Some snow fell: the cars are slower. */
    SNOWY,
    /** A lot of snow fell: the ploughs cannot keep up. */
    BURIED,
    /** Rocks fell on it: one lane is left. */
    ROCKS;

    /**
     * Get the key of its text.
     * 
     * @return The key in the strings files.
     */
    public String getKey()
    {
        return "road." + name().toLowerCase(Locale.ENGLISH);
    }

    /**
     * Tell whether there is snow on it.
     * 
     * @return <code>true</code> if there is.
     */
    public boolean isWhite()
    {
        return this == SNOWY || this == BURIED;
    }
}
