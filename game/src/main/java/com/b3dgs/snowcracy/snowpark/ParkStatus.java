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
package com.b3dgs.snowcracy.snowpark;

/**
 * Whether the snowpark, or a feature in it, can be ridden today.
 */
public enum ParkStatus
{
    /** There is no park. */
    NONE("park.status_none"),
    /** The run of the park was removed. */
    NO_RUN("park.status_no_run"),
    /** The shapers work there in the next night. */
    PLANNED("park.status_planned"),
    /** The run of the park is closed. */
    CLOSED("park.status_closed"),
    /** There is not enough snow. */
    SNOW("park.status_snow"),
    /** The wind is too strong to jump. */
    WIND("park.status_wind"),
    /** It can be ridden. */
    OPEN("park.status_open");

    /** The key of its text. */
    private final String key;

    /**
     * Create the status.
     * 
     * @param key The key of its text.
     */
    ParkStatus(String key)
    {
        this.key = key;
    }

    /**
     * Get the key of its text.
     * 
     * @return The key.
     */
    public String getKey()
    {
        return key;
    }
}
