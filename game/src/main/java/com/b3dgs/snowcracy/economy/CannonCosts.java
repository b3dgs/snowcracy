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
import com.b3dgs.snowcracy.resort.CannonLine;
import com.b3dgs.snowcracy.resort.CannonType;

/**
 * What it costs to build each model of snow cannon, read from a file.
 * 
 * @param prices The price of each model.
 */
public record CannonCosts(Map<CannonType, Price> prices)
{
    /** The format of the file. */
    public static final String FORMAT = "game.cannon_costs";
    /** The members of the file. */
    public static final Schema SCHEMA = new Schema();
    /** The kind and the version of the file. */
    private static final FormatHeader HEADER = SCHEMA.header(FORMAT, 1);
    /** The members of a price. */
    private static final Schema PRICE = new Schema();
    /** The price of a cannon. */
    private static final Parameter<Double> CANNON = PRICE.real("cannon")
                                                         .description("Price of a cannon, in Flakes.")
                                                         .min(0.0)
                                                         .required();
    /** The price of the pipes. */
    private static final Parameter<Double> METER = PRICE.real("meter")
                                                        .description("Price of a meter of pipes, in Flakes.")
                                                        .min(0.0)
                                                        .required();
    /** The price of each model, under its name in lower case. */
    private static final Map<CannonType, Parameter<Configuration>> TYPES = createTypes();
    /** The file of the game. */
    private static final ResourceKey FILE = new ResourceKey("economy/cannon-costs.json");
    /** What a cost is rounded to, in Flakes. */
    private static final double ROUND = 1000;

    /**
     * Create the costs.
     */
    public CannonCosts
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
    public static CannonCosts load(Resources resources)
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
    public static CannonCosts read(JsonValue root)
    {
        final Configuration file = new Configuration(root.asObject());
        HEADER.read(file);
        final Map<CannonType, Price> prices = new EnumMap<>(CannonType.class);
        TYPES.forEach((type, member) ->
        {
            final Configuration price = member.read(file);
            prices.put(type, new Price(CANNON.readDouble(price), METER.readDouble(price)));
        });
        file.checkAllRead();
        return new CannonCosts(prices);
    }

    /**
     * Declare the price of each model.
     * 
     * @return The members.
     */
    private static Map<CannonType, Parameter<Configuration>> createTypes()
    {
        final Map<CannonType, Parameter<Configuration>> types = new EnumMap<>(CannonType.class);
        for (final CannonType type : CannonType.values())
        {
            types.put(type,
                      SCHEMA.object(type.name().toLowerCase(Locale.ENGLISH), PRICE)
                            .description("Price of this model of snow cannon.")
                            .required());
        }
        return types;
    }

    /**
     * Get what it costs to build snow cannons, with the pipes along the run they cover.
     * 
     * @param line The cannons.
     * @return The cost, in Flakes, rounded to the thousand.
     */
    public long getCost(CannonLine line)
    {
        return getCost(line.type(), line.getCount(), line.getReach());
    }

    /**
     * Get what it costs to build snow cannons.
     * 
     * @param type Their model.
     * @param count Their number.
     * @param reach The length of run they cover, in meters.
     * @return The cost, in Flakes, rounded to the thousand.
     */
    public long getCost(CannonType type, int count, double reach)
    {
        final Price price = prices.get(type);
        return Math.round((price.cannon * count + price.meter * reach) / ROUND) * (long) ROUND;
    }

    /**
     * Get the costs of a difficulty.
     * 
     * @param difficulty How heavily each thing weighs.
     * @return The costs.
     */
    CannonCosts weigh(Difficulty difficulty)
    {
        final double factor = difficulty.getFactor(Weight.BUILDING);
        final Map<CannonType, Price> weighed = new EnumMap<>(CannonType.class);
        prices.forEach((type, price) -> weighed.put(type,
                                                    new Price(price.cannon * factor, price.meter * factor)));
        return new CannonCosts(weighed);
    }

    /**
     * The price of a model, in Flakes.
     * 
     * @param cannon The price of a cannon.
     * @param meter The price of a meter of the pipes and cables along the run.
     */
    public record Price(double cannon, double meter)
    {
        // Values only.
    }
}
