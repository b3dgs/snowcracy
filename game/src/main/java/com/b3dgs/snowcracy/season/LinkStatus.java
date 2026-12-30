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
package com.b3dgs.snowcracy.season;

/**
 * What the cable car between two resorts does.
 */
public enum LinkStatus
{
    /** There is none. */
    NONE("link.none"),
    /** It is built before the next winter. */
    PLANNED("link.planned"),
    /** The winter is over. */
    SEASON("link.season"),
    /** The wind is too strong. */
    WIND("link.wind"),
    /** Skiers cannot reach it on one side, or cannot come back. */
    UNREACHED("link.closed"),
    /** One of its stations was removed. */
    CUT("link.cut"),
    /** It runs. */
    OPEN("link.open"),
    /** There is no electricity. */
    POWER("link.power");

    /** The key of its text. */
    private final String key;

    /**
     * Create a status.
     * 
     * @param key The key of its text.
     */
    LinkStatus(String key)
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
