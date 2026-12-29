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
package com.b3dgs.snowcracy.snowmaking;

/**
 * Whether snow cannons work today, and why they do not.
 */
public enum CannonStatus
{
    /** They make snow. */
    WORKING("work.working"),
    /** They are not built yet. */
    PLANNED("status.planned"),
    /** The player stopped them. */
    STOPPED("work.stopped"),
    /** The automatic ones wait for their season. */
    RESTING("work.resting"),
    /** There is enough snow. */
    ENOUGH("work.enough"),
    /** The wind is too strong. */
    WIND("work.wind"),
    /** The air is too mild, or too humid. */
    MILD("work.mild");

    /** The key of its text. */
    private final String key;

    /**
     * Create the status.
     * 
     * @param key The key of its text.
     */
    CannonStatus(String key)
    {
        this.key = key;
    }

    /**
     * Get the key of its text in the strings.
     * 
     * @return The key.
     */
    public String getKey()
    {
        return key;
    }
}
