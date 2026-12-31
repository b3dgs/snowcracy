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
package com.b3dgs.snowcracy.snowpark;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;

/**
 * What a feature costs, needs and gives.
 * 
 * @param price The price to shape it or to put it there, in Flakes.
 * @param riders The people who can enjoy it in a day.
 * @param appeal How much it is liked.
 * @param snow The snow it needs, in centimeters.
 */
public record FeatureRule(int price, int riders, double appeal, double snow)
{
    /** The members of the file. */
    static final Schema SCHEMA = new Schema();
    /** The price. */
    private static final Parameter<Integer> PRICE_KEY = SCHEMA.integer("price")
                                                              .description("Price of the feature, in Flakes.")
                                                              .min(0)
                                                              .required();
    /** The people of a day. */
    private static final Parameter<Integer> RIDERS_KEY = SCHEMA.integer("riders")
                                                               .description("People who can enjoy it in a day.")
                                                               .min(1)
                                                               .required();
    /** How much it is liked. */
    private static final Parameter<Double> APPEAL_KEY = SCHEMA.real("appeal")
                                                              .description("How much it is liked, 1 for a rail.")
                                                              .min(0.0)
                                                              .required();
    /** The snow it needs. */
    private static final Parameter<Double> SNOW_KEY = SCHEMA.real("snow")
                                                            .description("Snow it needs, in cm.")
                                                            .min(0.0)
                                                            .required();

    /**
     * Read the rule.
     * 
     * @param file The object.
     * @return The rule.
     * @throws com.b3dgs.lionengine.DefinitionException If it is invalid.
     */
    static FeatureRule read(Configuration file)
    {
        return new FeatureRule(PRICE_KEY.readInt(file),
                               RIDERS_KEY.readInt(file),
                               APPEAL_KEY.readDouble(file),
                               SNOW_KEY.readDouble(file));
    }

    /**
     * Get the rule with another price.
     * 
     * @param factor What the price is multiplied by.
     * @return The rule.
     */
    FeatureRule weigh(double factor)
    {
        return new FeatureRule((int) Math.round(price * factor), riders, appeal, snow);
    }
}
