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

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;

/**
 * How long a kind of work lasts.
 * 
 * @param start The days of the smallest one.
 * @param more The days each kilometer adds, or each snow cannon.
 */
public record Duration(double start, double more)
{
    /** The members of the file. */
    static final Schema SCHEMA = new Schema();
    /** The days of the smallest one. */
    private static final Parameter<Double> START_KEY = SCHEMA.real("start")
                                                             .description("Days of the smallest one.")
                                                             .min(0.0)
                                                             .required();
    /** The days its size adds. */
    private static final Parameter<Double> MORE_KEY = SCHEMA.real("more")
                                                            .description("Days each km adds, or each snow cannon.")
                                                            .min(0.0)
                                                            .required();

    /**
     * Read the duration.
     * 
     * @param file The object.
     * @return The duration.
     * @throws com.b3dgs.lionengine.DefinitionException If it is invalid.
     */
    static Duration read(Configuration file)
    {
        return new Duration(START_KEY.readDouble(file), MORE_KEY.readDouble(file));
    }

    /**
     * Get the days of a work.
     * 
     * @param size Its length in kilometers, or the count of snow cannons.
     * @return The days, not rounded.
     */
    double getDays(double size)
    {
        return start + more * size;
    }
}
