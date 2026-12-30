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
import com.b3dgs.snowcracy.numeric.Maths;

/**
 * What the visitors pay to the resort.
 * 
 * @param leastPass The price of a day of lifts with almost no run open, in Flakes.
 * @param mostPass The price of a day of lifts in an endless resort, in Flakes.
 * @param kilometers The open runs that give the price half way between them, in kilometers.
 * @param passShare The largest part of a budget that goes in the lifts, from 0 to 1.
 * @param shopShare The part of what is left that the resort gets from its shops in a town with all services,
 *            from 0 to 1.
 */
public record Income(double leastPass, double mostPass, double kilometers, double passShare, double shopShare)
{
    /** The part of the shops that is left in a town where nothing is found. */
    private static final double LEAST_SHOPS = 0.4;
    /** The members of the file. */
    static final Schema SCHEMA = new Schema();
    /** Price of a day of lifts with few runs open. */
    private static final Parameter<Double> LEAST_KEY = SCHEMA.real("leastPass")
                                                             .description("Price of a day of lifts with few runs open.")
                                                             .min(0.0)
                                                             .required();
    /** Price of a day of lifts in an endless resort. */
    private static final Parameter<Double> MOST_KEY = SCHEMA.real("mostPass")
                                                            .description("Price of a day in an endless resort.")
                                                            .min(0.0)
                                                            .required();
    /** Open runs that give the price half way, in km. */
    private static final Parameter<Double> KILOMETERS_KEY = SCHEMA.real("kilometers")
                                                                  .description("Open runs for the price half way.")
                                                                  .min(1.0)
                                                                  .required();
    /** Largest part of a budget for the lifts. */
    private static final Parameter<Double> PASS_KEY = SCHEMA.real("passShare")
                                                            .description("Largest part of a budget for the lifts.")
                                                            .min(0.0)
                                                            .max(1.0)
                                                            .required();
    /** Part of the rest the resort gets. */
    private static final Parameter<Double> SHOP_KEY = SCHEMA.real("shopShare")
                                                            .description("Part of the rest the resort gets.")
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
    static Income read(Configuration file)
    {
        return new Income(LEAST_KEY.readDouble(file),
                          MOST_KEY.readDouble(file),
                          KILOMETERS_KEY.readDouble(file),
                          PASS_KEY.readDouble(file),
                          SHOP_KEY.readDouble(file));
    }

    /**
     * Get the price of a day of lifts, which follows what is open.
     * 
     * @param open The open runs, in kilometers.
     * @return The price, in Flakes, 0 with nothing open.
     */
    public int getPass(double open)
    {
        return open > 0 ? (int) Math.round(leastPass + (mostPass - leastPass) * open / (open + kilometers)) : 0;
    }

    /**
     * Get what somebody pays for the lifts: small budgets get a discount.
     * 
     * @param pass The price of the day, in Flakes.
     * @param budget What this person may spend in the day, in Flakes.
     * @return The price paid, in Flakes.
     */
    double getPaid(int pass, int budget)
    {
        return Math.min(pass, budget * passShare);
    }

    /**
     * Get what somebody leaves in the shops, for the skis, the meals and the leisure.
     * 
     * @param left What is left of the budget of the day, in Flakes.
     * @param services The part of what people look for in the town that they find, from 0 to 1.
     * @return What the resort gets, in Flakes.
     */
    double getShops(double left, double services)
    {
        return left * shopShare * Maths.mix(LEAST_SHOPS, 1, services);
    }
}
