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
package com.b3dgs.snowcracy.weather;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.difficulty.Weight;

/**
 * The wind of a climate.
 * 
 * @param chance The chance that a wet day is a storm, from 0 to 1.
 * @param water How many times more water falls in a storm.
 * @param breeze The strongest gusts of a mean day at {@link Climate#REFERENCE}, in kilometers per hour.
 * @param gusts The strongest gusts of a mean storm there, in kilometers per hour.
 */
public record Storms(double chance, double water, double breeze, double gusts)
{
    /** The members of the wind in a file. */
    static final Schema SCHEMA = new Schema();
    /** The chance of a storm. */
    private static final Parameter<Double> CHANCE_KEY = SCHEMA.real("chance")
                                                              .description("Chance that a wet day is a storm.")
                                                              .min(0.0)
                                                              .max(1.0)
                                                              .required();
    /** The water of a storm. */
    private static final Parameter<Double> WATER_KEY = SCHEMA.real("water")
                                                             .description("How many times more water falls in a storm.")
                                                             .min(1.0)
                                                             .required();
    /** The gusts of a mean day. */
    private static final Parameter<Double> BREEZE_KEY = SCHEMA.real("breeze")
                                                              .description("Gusts of a mean day at 1500 m, in km/h.")
                                                              .min(0.0)
                                                              .required();
    /** The gusts of a storm. */
    private static final Parameter<Double> GUSTS_KEY = SCHEMA.real("gusts")
                                                             .description("Gusts of a mean storm at 1500 m, in km/h.")
                                                             .min(0.0)
                                                             .required();

    /**
     * Read the wind.
     * 
     * @param file The object of the file.
     * @return The wind.
     * @throws com.b3dgs.lionengine.DefinitionException If it is invalid.
     */
    static Storms read(Configuration file)
    {
        return new Storms(CHANCE_KEY.readDouble(file),
                          WATER_KEY.readDouble(file),
                          BREEZE_KEY.readDouble(file),
                          GUSTS_KEY.readDouble(file));
    }

    /**
     * Get the wind of a difficulty.
     * 
     * @param difficulty How heavily each thing weighs.
     * @return The wind, with more or fewer storms.
     */
    Storms weigh(Difficulty difficulty)
    {
        return new Storms(Math.min(1, chance * difficulty.getFactor(Weight.STORMS)), water, breeze, gusts);
    }
}
