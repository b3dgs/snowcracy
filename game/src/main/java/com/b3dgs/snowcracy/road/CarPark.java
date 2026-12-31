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
 * A place for a car park away from the town. Those of the town are among its buildings.
 */
public enum CarPark
{
    /** Down in the valley, before the climb: a shuttle goes on from there. */
    VALLEY,
    /** Above the town, at the end of the road in hairpins. */
    HEIGHTS;

    /**
     * Get its name in the files, in lower case.
     * 
     * @return The name.
     */
    public String getName()
    {
        return name().toLowerCase(Locale.ENGLISH);
    }

    /**
     * Get the key of its text.
     * 
     * @return The key in the strings files.
     */
    public String getKey()
    {
        return "access." + getName();
    }
}
