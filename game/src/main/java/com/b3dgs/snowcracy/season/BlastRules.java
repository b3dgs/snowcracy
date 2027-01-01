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
package com.b3dgs.snowcracy.season;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.FormatHeader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.snowcracy.avalanche.DangerLevel;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.difficulty.Weight;

/**
 * What the blasting lines follow, read from a file.
 * 
 * @param level The danger of avalanches from which they work by themselves.
 * @param least The danger from which the player can have them work.
 * @param gusts The strongest gusts they work in, in kilometers per hour.
 * @param charge What a charge costs, in Flakes.
 */
public record BlastRules(DangerLevel level, DangerLevel least, double gusts, double charge)
{
    /** The format of the file. */
    public static final String FORMAT = "game.blasting";
    /** The members of the file. */
    public static final Schema SCHEMA = new Schema();
    /** The kind and the version of the file. */
    private static final FormatHeader HEADER = SCHEMA.header(FORMAT, 1);
    /** The danger from which they work by themselves. */
    private static final Parameter<Integer> LEVEL_KEY = SCHEMA.integer("level")
                                                              .description("Danger they work from by themselves.")
                                                              .min(1)
                                                              .max(DangerLevel.values().length)
                                                              .required();
    /** The danger from which the player can have them work. */
    private static final Parameter<Integer> LEAST_KEY = SCHEMA.integer("least")
                                                              .description("Danger the player can use them from.")
                                                              .min(1)
                                                              .max(DangerLevel.values().length)
                                                              .required();
    /** The strongest gusts they work in, in kilometers per hour. */
    private static final Parameter<Double> GUSTS_KEY = SCHEMA.real("gusts")
                                                             .description("Strongest gusts they work in, in km/h.")
                                                             .min(0.0)
                                                             .required();
    /** What a charge costs, in Flakes. */
    private static final Parameter<Double> CHARGE_KEY = SCHEMA.real("charge")
                                                              .description("Price of a charge, in Flakes.")
                                                              .min(0.0)
                                                              .required();

    /**
     * Read the rules.
     * 
     * @param root The file.
     * @return The rules.
     * @throws DefinitionException If it is invalid.
     */
    public static BlastRules read(JsonValue root)
    {
        final Configuration file = new Configuration(root.asObject());
        HEADER.read(file);
        final BlastRules rules = new BlastRules(DangerLevel.values()[LEVEL_KEY.readInt(file) - 1],
                                                DangerLevel.values()[LEAST_KEY.readInt(file) - 1],
                                                GUSTS_KEY.readDouble(file),
                                                CHARGE_KEY.readDouble(file));
        file.checkAllRead();
        return rules;
    }

    /**
     * Get what a morning costs.
     * 
     * @param charges The charges dropped.
     * @return The price, in Flakes.
     */
    public long getCost(int charges)
    {
        return Math.round(charge * charges);
    }

    /**
     * Get the rules with the difficulty the player chose.
     * 
     * @param difficulty The difficulty.
     * @return The rules.
     */
    BlastRules weigh(Difficulty difficulty)
    {
        return new BlastRules(level, least, gusts, charge * difficulty.getFactor(Weight.RUNNING));
    }
}
