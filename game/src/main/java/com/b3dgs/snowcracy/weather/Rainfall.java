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
 * The snow and the rain of a climate.
 * 
 * @param water The water of a mean wet day at {@link Climate#REFERENCE}, in millimeters.
 * @param gain The share gained for each kilometer up.
 * @param wetDays The mean length of the bad weather, in days.
 * @param dryDays The mean length of the fine weather, in days.
 * @param droughts The chance that the fine weather lasts, from 0 to 1.
 * @param droughtDays The mean length of the fine weather that lasts, in days.
 * @param winters How far from normal the water of a whole winter may be, as a share.
 */
public record Rainfall(double water,
                       double gain,
                       double wetDays,
                       double dryDays,
                       double droughts,
                       double droughtDays,
                       double winters)
{
    /** The members of the rainfall in a file. */
    static final Schema SCHEMA = new Schema();
    /** The water of a mean wet day. */
    private static final Parameter<Double> WATER_KEY = SCHEMA.real("water")
                                                             .description("Water of a mean wet day at 1500 m, in mm.")
                                                             .min(0.0)
                                                             .required();
    /** The share gained with the altitude. */
    private static final Parameter<Double> GAIN_KEY = SCHEMA.real("gain")
                                                            .description("Share gained for each kilometer up.")
                                                            .min(0.0)
                                                            .required();
    /** The mean length of the bad weather. */
    private static final Parameter<Double> WET = SCHEMA.real("wetDays")
                                                       .description("Mean length of the bad weather, in days.")
                                                       .min(1.0)
                                                       .required();
    /** The mean length of the fine weather. */
    private static final Parameter<Double> DRY = SCHEMA.real("dryDays")
                                                       .description("Mean length of the fine weather, in days.")
                                                       .min(1.0)
                                                       .required();
    /** The chance that the fine weather lasts. */
    private static final Parameter<Double> DROUGHTS_KEY = SCHEMA.real("droughts")
                                                                .description("Chance that the fine weather lasts.")
                                                                .min(0.0)
                                                                .max(1.0)
                                                                .required();
    /** The mean length of the fine weather that lasts. */
    private static final Parameter<Double> DROUGHT_DAYS = SCHEMA.real("droughtDays")
                                                                .description("Mean length when it lasts, in days.")
                                                                .min(1.0)
                                                                .required();
    /** The distance of a whole winter to normal. */
    private static final Parameter<Double> WINTERS_KEY = SCHEMA.real("winters")
                                                               .description("Distance of a whole winter to normal.")
                                                               .min(0.0)
                                                               .max(1.0)
                                                               .required();

    /**
     * Read the rainfall.
     * 
     * @param file The object of the file.
     * @return The rainfall.
     * @throws com.b3dgs.lionengine.DefinitionException If it is invalid.
     */
    static Rainfall read(Configuration file)
    {
        return new Rainfall(WATER_KEY.readDouble(file),
                            GAIN_KEY.readDouble(file),
                            WET.readDouble(file),
                            DRY.readDouble(file),
                            DROUGHTS_KEY.readDouble(file),
                            DROUGHT_DAYS.readDouble(file),
                            WINTERS_KEY.readDouble(file));
    }

    /**
     * Get the snow and the rain of a difficulty.
     * 
     * @param difficulty How heavily each thing weighs.
     * @return The snow and the rain, with more or less water and dry weather.
     */
    Rainfall weigh(Difficulty difficulty)
    {
        return new Rainfall(water * difficulty.getFactor(Weight.SNOWFALL),
                            gain,
                            wetDays,
                            dryDays,
                            Math.min(1, droughts * difficulty.getFactor(Weight.DROUGHTS)),
                            droughtDays,
                            Math.min(1, winters * difficulty.getFactor(Weight.WINTERS)));
    }
}
