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
 * What a building offers to the visitors, or to the resort.
 */
public enum Service
{
    /** Beds for those who stay. */
    BEDS("service.beds"),
    /** Places for those who come for a day, in cars or in buses. */
    PLACES("service.places"),
    /** Meals of a day. */
    MEALS("service.meals"),
    /** People who buy their food. */
    GROCERIES("service.groceries"),
    /** Skis to rent. */
    RENTAL("service.rental"),
    /** People who learn to ski. */
    SCHOOL("service.school"),
    /** People who have fun after the ski, or without it. */
    LEISURE("service.leisure"),
    /** Places for the snow groomers. */
    GROOMERS("service.groomers");

    /** The key of its text in the strings files. */
    private final String key;

    /**
     * Create a service.
     * 
     * @param key The key of its text in the strings files.
     */
    Service(String key)
    {
        this.key = key;
    }

    /**
     * Tell whether the people in the town use it, more or less as the needs tell.
     * 
     * @return <code>false</code> for the beds and the places, which bring them, and for the groomers.
     */
    public boolean isUsed()
    {
        return this != BEDS && this != PLACES && this != GROOMERS;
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
