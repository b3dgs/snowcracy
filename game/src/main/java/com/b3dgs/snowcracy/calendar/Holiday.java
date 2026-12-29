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
package com.b3dgs.snowcracy.calendar;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;

/**
 * School holidays.
 * 
 * @param key The key of their name in the strings files.
 * @param period When they are.
 */
public record Holiday(String key, Period period)
{
    /** The members of holidays in a file. */
    static final Schema SCHEMA = new Schema();
    /** The name. */
    private static final Parameter<String> NAME = SCHEMA.text("name")
                                                        .description("Key of the name in the strings files.")
                                                        .minLength(1)
                                                        .required();
    /** When they are. */
    private static final Parameter<Configuration> WHEN = SCHEMA.object("period", Period.SCHEMA)
                                                               .description("When the holidays are.")
                                                               .required();

    /**
     * Read holidays.
     * 
     * @param file The object of the file.
     * @return The holidays.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    static Holiday read(Configuration file)
    {
        return new Holiday(NAME.read(file), Period.read(WHEN.read(file)));
    }
}
