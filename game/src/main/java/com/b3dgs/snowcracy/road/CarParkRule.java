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
package com.b3dgs.snowcracy.road;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;

/**
 * What a car park away from the town costs, and how large it can be.
 * 
 * @param price The price of a place for one visitor, in Flakes.
 * @param most The most visitors whose cars it takes.
 * @param days The days of works for each place.
 */
public record CarParkRule(double price, int most, double days)
{
    /** The members of the file. */
    static final Schema SCHEMA = new Schema();
    /** The price of a place. */
    private static final Parameter<Double> PRICE_KEY = SCHEMA.real("price")
                                                             .description("Price for each visitor, in Flakes.")
                                                             .min(0.0)
                                                             .required();
    /** The largest one. */
    private static final Parameter<Integer> MOST_KEY = SCHEMA.integer("most")
                                                             .description("Most visitors whose cars it takes.")
                                                             .min(0)
                                                             .required();
    /** The works. */
    private static final Parameter<Double> DAYS_KEY = SCHEMA.real("days")
                                                            .description("Days of works for each visitor.")
                                                            .min(0.0)
                                                            .required();

    /**
     * Read the rule.
     * 
     * @param file The object.
     * @return The rule.
     * @throws com.b3dgs.lionengine.DefinitionException If it is invalid.
     */
    static CarParkRule read(Configuration file)
    {
        return new CarParkRule(PRICE_KEY.readDouble(file), MOST_KEY.readInt(file), DAYS_KEY.readDouble(file));
    }

    /**
     * Get the rule with other prices.
     * 
     * @param factor What the price is multiplied by.
     * @return The rule.
     */
    CarParkRule weigh(double factor)
    {
        return new CarParkRule(price * factor, most, days);
    }
}
