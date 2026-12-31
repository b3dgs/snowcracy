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

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;

/**
 * What the ski school changes in the opinion of a day.
 * 
 * @param missing The opinion left to those who find no place in a class.
 * @param pleasure The part of what is wrong that a good lesson makes forget.
 * @param pride The same on the day of a badge.
 */
public record SchoolOpinion(double missing, double pleasure, double pride)
{
    /** The members of the file. */
    static final Schema SCHEMA = new Schema();
    /** The least opinion. */
    private static final double LEAST = 0.05;
    /** The opinion left without a lesson. */
    private static final Parameter<Double> MISSING_KEY = SCHEMA.real("missing")
                                                               .description("Opinion left with no place in a class.")
                                                               .min(LEAST)
                                                               .max(1.0)
                                                               .required();
    /** The pleasure of a lesson. */
    private static final Parameter<Double> PLEASURE_KEY = SCHEMA.real("pleasure")
                                                                .description("Part of the loss a lesson gives back.")
                                                                .min(0.0)
                                                                .max(1.0)
                                                                .required();
    /** The pride of a badge. */
    private static final Parameter<Double> PRIDE_KEY = SCHEMA.real("pride")
                                                             .description("Part of the loss a badge gives back.")
                                                             .min(0.0)
                                                             .max(1.0)
                                                             .required();

    /**
     * Read the opinions.
     * 
     * @param file The object.
     * @return The opinions.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    static SchoolOpinion read(Configuration file)
    {
        return new SchoolOpinion(MISSING_KEY.readDouble(file),
                                 PLEASURE_KEY.readDouble(file),
                                 PRIDE_KEY.readDouble(file));
    }
}
