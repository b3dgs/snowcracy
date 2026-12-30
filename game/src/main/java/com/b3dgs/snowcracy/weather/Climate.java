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
import com.b3dgs.lionengine.FormatHeader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.snowcracy.difficulty.Difficulty;

/**
 * What the weather is made of, read from a file.
 * 
 * @param temperatures The temperatures.
 * @param rainfall The snow and the rain.
 * @param storms The wind.
 */
public record Climate(Temperatures temperatures, Rainfall rainfall, Storms storms)
{
    /** The altitude the values are given for, in meters. */
    public static final double REFERENCE = 1500;
    /** The format of the file. */
    public static final String FORMAT = "game.climate";
    /** The members of the file. */
    public static final Schema SCHEMA = new Schema();
    /** The kind and the version of the file. */
    private static final FormatHeader HEADER = SCHEMA.header(FORMAT, 1);
    /** The temperatures. */
    private static final Parameter<Configuration> TEMPERATURES_KEY = SCHEMA.object("temperatures", Temperatures.SCHEMA)
                                                                           .description("The temperatures.")
                                                                           .required();
    /** The snow and the rain. */
    private static final Parameter<Configuration> RAINFALL_KEY = SCHEMA.object("rainfall", Rainfall.SCHEMA)
                                                                       .description("The snow and the rain.")
                                                                       .required();
    /** The wind. */
    private static final Parameter<Configuration> STORMS_KEY = SCHEMA.object("storms", Storms.SCHEMA)
                                                                     .description("The wind.")
                                                                     .required();

    /**
     * Read a climate.
     * 
     * @param root The content of the file.
     * @return The climate.
     * @throws com.b3dgs.lionengine.DefinitionException If it is invalid.
     */
    public static Climate read(JsonValue root)
    {
        final Configuration file = new Configuration(root.asObject());
        HEADER.read(file);
        final Climate climate = new Climate(Temperatures.read(TEMPERATURES_KEY.read(file)),
                                            Rainfall.read(RAINFALL_KEY.read(file)),
                                            Storms.read(STORMS_KEY.read(file)));
        file.checkAllRead();
        return climate;
    }

    /**
     * Get the climate of a difficulty.
     * 
     * @param difficulty How heavily each thing weighs.
     * @return The climate.
     */
    public Climate weigh(Difficulty difficulty)
    {
        return new Climate(temperatures.weigh(difficulty), rainfall.weigh(difficulty), storms.weigh(difficulty));
    }
}
