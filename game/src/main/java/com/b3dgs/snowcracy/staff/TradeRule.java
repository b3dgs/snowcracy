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
package com.b3dgs.snowcracy.staff;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;

/**
 * What the people of a trade ask.
 * 
 * @param wage The usual pay of one of them, a day of winter, in Flakes.
 * @param locals Those who live there and work for the resort every winter.
 */
public record TradeRule(double wage, int locals)
{
    /** The members of the file. */
    static final Schema SCHEMA = new Schema();
    /** The usual pay. */
    private static final Parameter<Double> WAGE_KEY = SCHEMA.real("wage")
                                                            .description("Usual pay of a day of winter, in Flakes.")
                                                            .min(0.0)
                                                            .required();
    /** Those who live there. */
    private static final Parameter<Integer> LOCALS_KEY = SCHEMA.integer("locals")
                                                               .description("People who live there and always come.")
                                                               .min(0)
                                                               .required();

    /**
     * Read the rule.
     * 
     * @param file The object.
     * @return The rule.
     * @throws com.b3dgs.lionengine.DefinitionException If it is invalid.
     */
    static TradeRule read(Configuration file)
    {
        return new TradeRule(WAGE_KEY.readDouble(file), LOCALS_KEY.readInt(file));
    }

    /**
     * Get the rule with another pay.
     * 
     * @param factor What the pay is multiplied by.
     * @return The rule.
     */
    TradeRule weigh(double factor)
    {
        return new TradeRule(wage * factor, locals);
    }
}
