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
package com.b3dgs.snowcracy.avalanche;

/**
 * The levels of the European avalanche danger scale, from the lowest to the highest.
 */
public enum DangerLevel
{
    /** Nothing slides but on a few very steep slopes. */
    LOW("danger.low"),
    /** Something slides on some steep slopes. */
    MODERATE("danger.moderate"),
    /** One skier can be enough on many steep slopes. */
    CONSIDERABLE("danger.considerable"),
    /** One skier is enough on most of the steep slopes, and large ones come down alone. */
    HIGH("danger.high"),
    /** Many very large ones come down alone. */
    VERY_HIGH("danger.very_high");

    /** The key of its name. */
    private final String key;

    /**
     * Create a level.
     * 
     * @param key The key of its name.
     */
    DangerLevel(String key)
    {
        this.key = key;
    }

    /**
     * Get the key of its name.
     * 
     * @return The key.
     */
    public String getKey()
    {
        return key;
    }

    /**
     * Get its number on the scale.
     * 
     * @return The number, from 1 to 5.
     */
    public int getNumber()
    {
        return ordinal() + 1;
    }

    /**
     * Tell whether the danger is at least the one of another level.
     * 
     * @param other The other level.
     * @return <code>true</code> if it is as high or higher.
     */
    public boolean isAtLeast(DangerLevel other)
    {
        return compareTo(other) >= 0;
    }
}
