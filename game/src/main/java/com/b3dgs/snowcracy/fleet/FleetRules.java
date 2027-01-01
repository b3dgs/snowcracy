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
package com.b3dgs.snowcracy.fleet;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.FormatHeader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.difficulty.Weight;

/**
 * What a snow groomer does and costs, read from a file.
 * 
 * @param reach The runs a groomer covers in a usual night, in kilometers.
 * @param drivers The drivers of a groomer, one after the other in the night.
 * @param price The price of a groomer, in Flakes.
 * @param resale The share of this price that comes back when it is sold.
 */
public record FleetRules(double reach, int drivers, long price, double resale)
{
    /** The format of the file. */
    public static final String FORMAT = "game.groomers";
    /** The members of the file. */
    public static final Schema SCHEMA = new Schema();
    /** The kind and the version of the file. */
    private static final FormatHeader HEADER = SCHEMA.header(FORMAT, 1);
    /** The runs a groomer covers in a usual night. */
    private static final Parameter<Double> REACH_VALUE = SCHEMA.real("reach")
                                                                    .description("Kilometers of run in a usual night.")
                                                                    .min(1.0)
                                                                    .required();
    /** The drivers of a groomer. */
    private static final Parameter<Integer> DRIVERS_VALUE = SCHEMA.integer("drivers")
                                                                          .description("Drivers of a groomer a night.")
                                                                          .min(1)
                                                                          .required();
    /** The price of a groomer. */
    private static final Parameter<Integer> PRICE_VALUE = SCHEMA.integer("price")
                                                                        .description("Price of a groomer, in Flakes.")
                                                                        .min(0)
                                                                        .required();
    /** The share of this price that comes back. */
    private static final Parameter<Double> RESALE_VALUE = SCHEMA.real("resale")
                                                                     .description("Share of the price when sold.")
                                                                     .min(0.0)
                                                                     .max(1.0)
                                                                     .required();

    /**
     * Read the rules.
     * 
     * @param root The content of the file.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    public static FleetRules read(JsonValue root)
    {
        final Configuration file = new Configuration(root.asObject());
        HEADER.read(file);
        final FleetRules rules = new FleetRules(REACH_VALUE.readDouble(file),
                                                DRIVERS_VALUE.readInt(file),
                                                PRICE_VALUE.readInt(file),
                                                RESALE_VALUE.readDouble(file));
        file.checkAllRead();
        return rules;
    }

    /**
     * Get the rules of a difficulty, from these ones.
     * 
     * @param difficulty How heavily each thing weighs.
     * @return The rules.
     */
    public FleetRules weigh(Difficulty difficulty)
    {
        return new FleetRules(reach, drivers, Math.round(price * difficulty.getFactor(Weight.BUILDING)), resale);
    }

    /**
     * Get the groomers some runs need.
     * 
     * @param kilometers The length of the runs, in kilometers.
     * @return The count, rounded up.
     */
    public int getNeeded(double kilometers)
    {
        return (int) Math.ceil(kilometers / reach);
    }

    /**
     * Get what comes back when a groomer is sold.
     * 
     * @return The money, in Flakes.
     */
    public long getSale()
    {
        return Math.round(price * resale);
    }
}
