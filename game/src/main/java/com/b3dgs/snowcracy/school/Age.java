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
package com.b3dgs.snowcracy.school;

/**
 * Who learns: children and adults have their own classes and their own badges.
 */
public enum Age
{
    /** The children. */
    CHILD("school.child"),
    /** The adults. */
    ADULT("school.adult");

    /** The key of the name of its classes. */
    private final String key;

    /**
     * Create an age.
     * 
     * @param key The key of the name of its classes.
     */
    Age(String key)
    {
        this.key = key;
    }

    /**
     * Get the key of the name of its classes.
     * 
     * @return The key in the strings files.
     */
    public String getKey()
    {
        return key;
    }
}
