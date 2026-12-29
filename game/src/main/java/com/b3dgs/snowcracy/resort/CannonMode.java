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
 * How much snow the cannons of a line make.
 */
public enum CannonMode
{
    /** They work by themselves until there is enough snow, in their season only. */
    AUTOMATIC("cannon.automatic"),
    /** They work whenever it is cold enough, until the snow is very deep. */
    FULL("cannon.full"),
    /** They are stopped. */
    STOPPED("cannon.stopped");

    /** The key of its name. */
    private final String key;

    /**
     * Create the mode.
     * 
     * @param key The key of its name.
     */
    CannonMode(String key)
    {
        this.key = key;
    }

    /**
     * Get the key of its name in the strings.
     * 
     * @return The key.
     */
    public String getKey()
    {
        return key;
    }
}
