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
package com.b3dgs.snowcracy.overlay;

import java.util.Locale;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.resort.Text;

/**
 * The texts of the map in the language of the player.
 */
public final class Words
{
    /** The texts of the game. */
    private final StringTable strings;

    /**
     * Create the texts.
     * 
     * @param strings The texts of the game.
     */
    public Words(StringTable strings)
    {
        super();
        this.strings = strings;
    }

    /**
     * Get a text.
     * 
     * @param key Its key in the strings files.
     * @param parts What replaces its placeholders.
     * @return The text.
     */
    String get(String key, String... parts)
    {
        return strings.append(new StringBuilder(), key, parts).toString();
    }

    /**
     * Get a name.
     * 
     * @param name The name.
     * @return The text.
     */
    public String get(Text name)
    {
        return name.part().isEmpty() ? get(name.key()) : get(name.key(), get(name.part()));
    }

    /**
     * Get a name in capital letters.
     * 
     * @param name The name.
     * @return The text.
     */
    String getUpper(Text name)
    {
        return get(name).toUpperCase(Locale.ROOT);
    }
}
