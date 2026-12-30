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

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.FormatHeader;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.difficulty.Weight;
import com.b3dgs.snowcracy.resort.LiftType;

/**
 * What it costs to build each type of lift, read from a file.
 * 
 * @param prices The price of each type.
 */
public record LiftCosts(Map<LiftType, Price> prices)
{
    /** The format of the file. */
    public static final String FORMAT = "game.lift_costs";
    /** The members of the file. */
    public static final Schema SCHEMA = new Schema();
    /** The kind and the version of the file. */
    private static final FormatHeader HEADER = SCHEMA.header(FORMAT, 1);
    /** The members of a price. */
    private static final Schema PRICE = new Schema();
    /** The price of the two stations. */
    private static final Parameter<Double> STATIONS = PRICE.real("stations")
                                                           .description("Price of the two stations, in Flakes.")
                                                           .min(0.0)
                                                           .required();
    /** The price of the line. */
    private static final Parameter<Double> METER = PRICE.real("meter")
                                                        .description("Price of a meter of line, in Flakes.")
                                                        .min(0.0)
                                                        .required();
    /** The price of what is in the middle. */
    private static final Parameter<Double> MIDDLE = PRICE.real("middle")
                                                         .description("Price of a turn or a mid station, in Flakes.")
                                                         .min(0.0)
                                                         .required();
    /** The price of each type, under its name in lower case. */
    private static final Map<LiftType, Parameter<Configuration>> TYPES = createTypes();
    /** The file of the game. */
    private static final ResourceKey FILE = new ResourceKey("economy/lift-costs.json");
    /** What a cost is rounded to, in Flakes. */
    private static final double ROUND = 1000;

    /**
     * Create the costs.
     */
    public LiftCosts
    {
        prices = Map.copyOf(prices);
    }

    /**
     * Load the costs of the game.
     * 
     * @param resources The game resources.
     * @return The costs.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is invalid.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     */
    public static LiftCosts load(Resources resources)
    {
        return read(resources.readJson(FILE, new JsonReader()));
    }

    /**
     * Read the costs.
     * 
     * @param root The content of the file.
     * @return The costs.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    public static LiftCosts read(JsonValue root)
    {
        final Configuration file = new Configuration(root.asObject());
        HEADER.read(file);
        final Map<LiftType, Price> prices = new EnumMap<>(LiftType.class);
        TYPES.forEach((type, member) ->
        {
            final Configuration price = member.read(file);
            prices.put(type, new Price(STATIONS.readDouble(price), METER.readDouble(price), MIDDLE.readDouble(price)));
        });
        file.checkAllRead();
        return new LiftCosts(prices);
    }

    /**
     * Declare the price of each type.
     * 
     * @return The members.
     */
    private static Map<LiftType, Parameter<Configuration>> createTypes()
    {
        final Map<LiftType, Parameter<Configuration>> types = new EnumMap<>(LiftType.class);
        for (final LiftType type : LiftType.values())
        {
            types.put(type,
                      SCHEMA.object(type.name().toLowerCase(Locale.ENGLISH), PRICE)
                            .description("Price of this type of lift.")
                            .required());
        }
        return types;
    }

    /**
     * Get what it costs to build a lift in a straight line.
     * 
     * @param type Its type.
     * @param length The length of its cable, in meters.
     * @return The cost, in Flakes, rounded to the thousand.
     */
    public long getCost(LiftType type, double length)
    {
        final Price price = prices.get(type);
        return round(price.stations + price.meter * length);
    }

    /**
     * Get what it costs to build a lift with a turn or a mid station.
     * 
     * @param type Its type.
     * @param length The length of its cable, in meters.
     * @return The cost, in Flakes, rounded to the thousand.
     */
    public long getBentCost(LiftType type, double length)
    {
        final Price price = prices.get(type);
        return round(price.stations + price.meter * length + price.middle);
    }

    /**
     * Round a cost.
     * 
     * @param cost The cost, in Flakes.
     * @return The cost, rounded to the thousand.
     */
    private static long round(double cost)
    {
        return Math.round(cost / ROUND) * (long) ROUND;
    }

    /**
     * Get the costs of a difficulty.
     * 
     * @param difficulty How heavily each thing weighs.
     * @return The costs.
     */
    LiftCosts weigh(Difficulty difficulty)
    {
        final double factor = difficulty.getFactor(Weight.BUILDING);
        final Map<LiftType, Price> weighed = new EnumMap<>(LiftType.class);
        prices.forEach((type, price) -> weighed.put(type,
                                                    new Price(price.stations * factor,
                                                              price.meter * factor,
                                                              price.middle * factor)));
        return new LiftCosts(weighed);
    }

    /**
     * The price of a type of lift, in Flakes.
     * 
     * @param stations The price of the two stations, with the motor.
     * @param meter The price of a meter of line, with its towers and what carries the skiers.
     * @param middle The price of a turn or of a mid station.
     */
    public record Price(double stations, double meter, double middle)
    {
        // Values only.
    }
}
