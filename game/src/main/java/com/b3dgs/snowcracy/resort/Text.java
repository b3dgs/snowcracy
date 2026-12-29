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

import java.util.Objects;

/**
 * A name in the language of the player: keys of the strings files, never words.
 * 
 * @param key The key of the text.
 * @param part The key of the text that takes the place of <code>{0}</code>, empty without one.
 */
public record Text(String key, String part)
{
    /**
     * Create a name.
     */
    public Text
    {
        Objects.requireNonNull(key);
        Objects.requireNonNull(part);
    }

    /**
     * Create a name of one text.
     * 
     * @param key The key of the text.
     */
    public Text(String key)
    {
        this(key, "");
    }
}
