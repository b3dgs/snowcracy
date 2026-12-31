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
package com.b3dgs.snowcracy.economy;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;

/**
 * What the visitors pay for the lessons of the ski school.
 * 
 * @param child The price of a day for a child, in Flakes.
 * @param adult The price of a day for an adult, in Flakes.
 * @param most The largest part of what is left of a budget.
 * @param share The part the resort gets, once the instructors are paid.
 */
public record LessonRules(double child, double adult, double most, double share)
{
    /** The members of the file. */
    static final Schema SCHEMA = new Schema();
    /** The price for a child. */
    private static final Parameter<Double> CHILD_KEY = SCHEMA.real("child")
                                                             .description("Price of a day for a child.")
                                                             .min(0.0)
                                                             .required();
    /** The price for an adult. */
    private static final Parameter<Double> ADULT_KEY = SCHEMA.real("adult")
                                                             .description("Price of a day for an adult.")
                                                             .min(0.0)
                                                             .required();
    /** The largest part of a budget. */
    private static final Parameter<Double> MOST_KEY = SCHEMA.real("most")
                                                            .description("Largest part of what is left.")
                                                            .min(0.0)
                                                            .max(1.0)
                                                            .required();
    /** The part of the resort. */
    private static final Parameter<Double> SHARE_KEY = SCHEMA.real("share")
                                                             .description("Part left once instructors are paid.")
                                                             .min(0.0)
                                                             .max(1.0)
                                                             .required();

    /**
     * Read the rules.
     * 
     * @param file The object.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    static LessonRules read(Configuration file)
    {
        return new LessonRules(CHILD_KEY.readDouble(file),
                               ADULT_KEY.readDouble(file),
                               MOST_KEY.readDouble(file),
                               SHARE_KEY.readDouble(file));
    }

    /**
     * Get what a party pays for a day.
     * 
     * @param children The children in a class.
     * @param adults The adults in a class.
     * @param left What the lifts and the equipment leave of the budget of each one, in Flakes.
     * @return The price for all of them, in Flakes.
     */
    double getPaid(int children, int adults, double left)
    {
        final double dearest = left * most;
        return children * Math.min(child, dearest) + adults * Math.min(adult, dearest);
    }
}
