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
 * The temperatures of a climate, in degrees Celsius.
 * 
 * @param mean The mean of the year at the level of the sea.
 * @param swing How much the warmest and the coldest days of a normal year are from the mean.
 * @param lapse How much is lost for each kilometer up.
 * @param spread How far from normal the days are.
 * @param memory How much of this distance stays the next day, from 0 to 1.
 * @param winters How far from normal a whole winter may be.
 */
public record Temperatures(double mean, double swing, double lapse, double spread, double memory, double winters)
{
    /** The members of the temperatures in a file. */
    static final Schema SCHEMA = new Schema();
    /** The mean of the year. */
    private static final Parameter<Double> MEAN_KEY = SCHEMA.real("mean")
                                                            .description("Mean of the year at sea level, in °C.")
                                                            .required();
    /** The distance of the seasons to the mean. */
    private static final Parameter<Double> SWING_KEY = SCHEMA.real("swing")
                                                             .description("Distance of the seasons to the mean, in °C.")
                                                             .min(0.0)
                                                             .required();
    /** The loss with the altitude. */
    private static final Parameter<Double> LAPSE_KEY = SCHEMA.real("lapse")
                                                             .description("Loss for each kilometer up, in °C.")
                                                             .min(0.0)
                                                             .required();
    /** The distance of the days to normal. */
    private static final Parameter<Double> SPREAD_KEY = SCHEMA.real("spread")
                                                              .description("Distance of the days to normal, in °C.")
                                                              .min(0.0)
                                                              .required();
    /** The share that stays the next day. */
    private static final Parameter<Double> MEMORY_KEY = SCHEMA.real("memory")
                                                              .description("Share of this distance kept the next day.")
                                                              .min(0.0)
                                                              .max(1.0)
                                                              .required();
    /** The distance of a whole winter to normal. */
    private static final Parameter<Double> WINTERS_KEY = SCHEMA.real("winters")
                                                               .description("Distance of a winter to normal, in °C.")
                                                               .min(0.0)
                                                               .required();

    /**
     * Read the temperatures.
     * 
     * @param file The object of the file.
     * @return The temperatures.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    static Temperatures read(Configuration file)
    {
        return new Temperatures(MEAN_KEY.readDouble(file),
                                SWING_KEY.readDouble(file),
                                LAPSE_KEY.readDouble(file),
                                SPREAD_KEY.readDouble(file),
                                MEMORY_KEY.readDouble(file),
                                WINTERS_KEY.readDouble(file));
    }

    /**
     * Get the temperatures of a difficulty.
     * 
     * @param difficulty How heavily each thing weighs.
     * @return The temperatures, with warm and cold days and winters farther from normal or closer.
     */
    Temperatures weigh(Difficulty difficulty)
    {
        return new Temperatures(mean,
                                swing,
                                lapse,
                                spread * difficulty.getFactor(Weight.SPELLS),
                                memory,
                                winters * difficulty.getFactor(Weight.WINTERS));
    }
}
