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
package com.b3dgs.snowcracy.visitors;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;

/**
 * The members of a file that give a number to each value of an enumeration, under its name in lower case.
 * 
 * @param <E> The enumeration.
 */
final class EnumTable<E extends Enum<E>>
{
    /** The enumeration. */
    private final Class<E> type;
    /** The members. */
    private final Schema schema = new Schema();
    /** The member of each value. */
    private final Map<E, Parameter<Double>> members;

    /**
     * Declare the members.
     * 
     * @param type The enumeration.
     * @param description What each number is.
     */
    EnumTable(Class<E> type, String description)
    {
        this(type, description, 1);
    }

    /**
     * Declare the members.
     * 
     * @param type The enumeration.
     * @param description What each number is.
     * @param most The highest number.
     */
    EnumTable(Class<E> type, String description, double most)
    {
        super();
        this.type = type;
        members = new EnumMap<>(type);
        for (final E value : type.getEnumConstants())
        {
            members.put(value,
                        schema.real(value.name().toLowerCase(Locale.ENGLISH))
                              .description(description)
                              .min(0.0)
                              .max(most)
                              .required());
        }
    }

    /**
     * Declare the object that holds the members.
     * 
     * @param parent The members of its parent.
     * @param name Its name.
     * @param description What it is.
     * @return The member of the parent.
     */
    Parameter<Configuration> declare(Schema parent, String name, String description)
    {
        return parent.object(name, schema).description(description).required();
    }

    /**
     * Read the numbers.
     * 
     * @param file The object.
     * @return The number of each value.
     * @throws com.b3dgs.lionengine.DefinitionException If one is invalid.
     */
    Map<E, Double> read(Configuration file)
    {
        final Map<E, Double> values = new EnumMap<>(type);
        members.forEach((value, member) -> values.put(value, member.read(file)));
        return values;
    }
}
