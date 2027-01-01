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
package com.b3dgs.snowcracy.operation;

/**
 * Whether a lift or a run is open, and why it is not.
 */
public enum Status
{
    /** Skiers use it. */
    OPEN("status.open"),
    /** It is not built yet. */
    PLANNED("status.planned"),
    /** The winter did not start, or is over. */
    SEASON("status.season"),
    /** There is too little snow. */
    SNOW("status.snow"),
    /** The wind is too strong. */
    WIND("status.wind"),
    /** It broke down and is under repair. */
    BROKEN("status.broken"),
    /** Nobody is there to run it. */
    STAFF("status.staff"),
    /** There is no electricity. */
    POWER("status.power"),
    /** The snow above it is unstable. */
    AVALANCHE("status.avalanche"),
    /** It is too icy and too steep for the skiers of its level. */
    DANGER("status.danger"),
    /** The player keeps it closed. */
    ORDER("status.order"),
    /** Nothing open leads there and back, or it leads to nothing open. */
    LINK("status.link");

    /** The key of its text. */
    private final String key;

    /**
     * Create the status.
     * 
     * @param key The key of its text.
     */
    Status(String key)
    {
        this.key = key;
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
