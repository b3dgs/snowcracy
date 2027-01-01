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
 * What the player asks of a lift or of a run.
 */
public enum Order
{
    /** It opens and closes by itself. */
    AUTOMATIC("cannon.automatic"),
    /** It opens with the least snow, and even when it is dangerous. */
    OPEN("order.open"),
    /** It stays closed. */
    CLOSED("order.closed");

    /** The key of its text. */
    private final String key;

    /**
     * Create an order.
     * 
     * @param key The key of its text.
     */
    Order(String key)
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
