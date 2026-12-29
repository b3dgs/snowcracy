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
package com.b3dgs.snowcracy.snowmaking;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.FormatHeader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.snowcracy.calendar.Period;
import com.b3dgs.snowcracy.resort.CannonMode;
import com.b3dgs.snowcracy.terrain.Terrain;
import com.b3dgs.snowcracy.weather.Sky;

/**
 * How snow is made, read from a file.
 * 
 * @param season When the automatic cannons work.
 * @param automaticDepth The snow the automatic cannons keep, in centimeters.
 * @param fullDepth The snow where the others stop, in centimeters.
 * @param width The width of a run under this snow, in meters.
 * @param density The density of this snow, in kilograms for a cubic meter.
 * @param share The share of the water that becomes snow on the run.
 * @param humidity The humidity of the air under each sky, from 0 to 1.
 */
public record SnowmakingRules(Period season,
                              double automaticDepth,
                              double fullDepth,
                              double width,
                              double density,
                              double share,
                              Map<Sky, Double> humidity)
{
    /** The format of the file. */
    public static final String FORMAT = "game.snowmaking";
    /** The members of the file. */
    public static final Schema SCHEMA = new Schema();
    /** The kind and the version of the file. */
    private static final FormatHeader HEADER = SCHEMA.header(FORMAT, 1);
    /** The least density, that of fresh snow. */
    private static final double LIGHT = 100;
    /** The season. */
    private static final Parameter<Configuration> SEASON_KEY = SCHEMA.object("season", Period.SCHEMA)
                                                                     .description("When automatic cannons work.")
                                                                     .required();
    /** The snow the automatic cannons keep. */
    private static final Parameter<Double> AUTOMATIC_KEY = SCHEMA.real("automaticDepth")
                                                                 .description("Snow automatic cannons keep, in cm.")
                                                                 .min(0.0)
                                                                 .required();
    /** The snow where the others stop. */
    private static final Parameter<Double> FULL_KEY = SCHEMA.real("fullDepth")
                                                            .description("Snow where the others stop, in cm.")
                                                            .min(0.0)
                                                            .required();
    /** The width of a run. */
    private static final Parameter<Double> WIDTH_KEY = SCHEMA.real("width")
                                                             .description("Width of run they cover, in m.")
                                                             .min(1.0)
                                                             .required();
    /** The density. */
    private static final Parameter<Double> DENSITY_KEY = SCHEMA.real("density")
                                                               .description("Density of this snow, in kg/m3.")
                                                               .min(LIGHT)
                                                               .required();
    /** The yield. */
    private static final Parameter<Double> YIELD_KEY = SCHEMA.real("yield")
                                                             .description("Share of the water that stays on the run.")
                                                             .min(1.0 / LIGHT)
                                                             .max(1.0)
                                                             .required();
    /** The members of the humidity. */
    private static final Schema SKIES_SCHEMA = new Schema();
    /** The humidity under each sky, under its name in lower case. */
    private static final Map<Sky, Parameter<Double>> SKIES = createSkies();
    /** The humidity. */
    private static final Parameter<Configuration> HUMIDITY_KEY = SCHEMA.object("humidity", SKIES_SCHEMA)
                                                                       .description("Humidity of the air.")
                                                                       .required();
    /** The density of water, in kilograms for a cubic meter. */
    private static final double WATER = 1000;
    /** The cooling of dry air at 0 °C, in °C. */
    private static final double COOLING = 7.2;
    /** How much it grows with each degree, in °C. */
    private static final double COOLING_GAIN = 0.35;
    /** The least cooling of dry air, in °C. */
    private static final double LEAST_COOLING = 3;

    /**
     * Create the rules.
     */
    public SnowmakingRules
    {
        humidity = Map.copyOf(humidity);
    }

    /**
     * Read the rules.
     * 
     * @param root The content of the file.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    public static SnowmakingRules read(JsonValue root)
    {
        final Configuration file = new Configuration(root.asObject());
        HEADER.read(file);
        final Configuration skies = HUMIDITY_KEY.read(file);
        final Map<Sky, Double> humidity = new EnumMap<>(Sky.class);
        SKIES.forEach((sky, share) -> humidity.put(sky, share.read(skies)));
        final SnowmakingRules rules = new SnowmakingRules(Period.read(SEASON_KEY.read(file)),
                                                          AUTOMATIC_KEY.readDouble(file),
                                                          FULL_KEY.readDouble(file),
                                                          WIDTH_KEY.readDouble(file),
                                                          DENSITY_KEY.readDouble(file),
                                                          YIELD_KEY.readDouble(file),
                                                          humidity);
        file.checkAllRead();
        return rules;
    }

    /**
     * Create the snow making of an area, without any snow.
     * 
     * @param terrain The ground.
     * @return The snow making.
     */
    public Snowmaking create(Terrain terrain)
    {
        return new Snowmaking(terrain, this);
    }

    /**
     * Declare the humidity under each sky.
     * 
     * @return The members.
     */
    private static Map<Sky, Parameter<Double>> createSkies()
    {
        final Map<Sky, Parameter<Double>> skies = new EnumMap<>(Sky.class);
        for (final Sky sky : Sky.values())
        {
            skies.put(sky,
                      SKIES_SCHEMA.real(sky.name().toLowerCase(Locale.ENGLISH))
                                  .description("Humidity under this sky, from 0 to 1.")
                                  .min(0.0)
                                  .max(1.0)
                                  .required());
        }
        return skies;
    }

    /**
     * Get the wet-bulb temperature, which decides whether water freezes in the air: the drier the air, the colder.
     * 
     * @param temperature The temperature, in °C.
     * @param sky The sky.
     * @return The wet-bulb temperature, in °C.
     */
    public double getWetBulb(double temperature, Sky sky)
    {
        final double cooling = Math.max(LEAST_COOLING, COOLING + COOLING_GAIN * temperature);
        return temperature - (1 - humidity.get(sky).doubleValue()) * cooling;
    }

    /**
     * Get the snow that water gives on the run.
     * 
     * @param water The water, in cubic meters.
     * @return The snow, in cubic meters.
     */
    public double getSnow(double water)
    {
        return water * share * WATER / density;
    }

    /**
     * Get the snow where cannons stop.
     * 
     * @param mode Their mode.
     * @return The depth, in centimeters.
     */
    public double getDepth(CannonMode mode)
    {
        return switch (mode)
        {
            case AUTOMATIC -> automaticDepth;
            case FULL -> fullDepth;
            case STOPPED -> 0;
        };
    }
}
