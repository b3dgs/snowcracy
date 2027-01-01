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
package com.b3dgs.snowcracy.town;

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

/**
 * What the buildings of the town cost and offer, read from a file.
 * 
 * @param road The price of a cell of road, in Flakes.
 * @param roadDays The days the works of a road last.
 * @param buildings What each type the player can build is.
 * @param needs The part of the people of each service who use it in a day.
 */
public record TownRules(long road, int roadDays, Map<StructureType, Building> buildings, Map<Service, Double> needs)
{
    /** The format of the file. */
    public static final String FORMAT = "game.town";
    /** The members of the file. */
    public static final Schema SCHEMA = new Schema();
    /** The kind and the version of the file. */
    private static final FormatHeader HEADER = SCHEMA.header(FORMAT, 1);
    /** The members of a building. */
    private static final Schema BUILDING = new Schema();
    /** The members of the needs. */
    private static final Schema SERVED = new Schema();
    /** The price of a building. */
    private static final Parameter<Integer> PRICE = BUILDING.integer("price")
                                                            .description("What the resort pays of it, in Flakes.")
                                                            .min(0)
                                                            .required();
    /** The capacity of a building. */
    private static final Parameter<Integer> CAPACITY = BUILDING.integer("capacity")
                                                               .description("People it can take in a day or a night.")
                                                               .min(1)
                                                               .required();
    /** The rent of a bed. */
    private static final Parameter<Double> RENT = BUILDING.real("rent")
                                                          .description("What a bed brings for a night, in Flakes.")
                                                          .min(0.0)
                                                          .defaultValue(0.0);
    /** The works. */
    private static final Parameter<Integer> DAYS = BUILDING.integer("days")
                                                           .description("Days its works last.")
                                                           .min(1)
                                                           .required();
    /** The works of a road. */
    private static final Parameter<Integer> ROAD_DAYS = SCHEMA.integer("road_days")
                                                              .description("Days the works of a road last.")
                                                              .min(1)
                                                              .required();
    /** The price of a road. */
    private static final Parameter<Integer> ROAD_PRICE = SCHEMA.integer("road")
                                                         .description("Price of a cell of road, in Flakes.")
                                                         .min(0)
                                                         .required();
    /** Each building, under its name in lower case. */
    private static final Map<StructureType, Parameter<Configuration>> TYPES = createTypes();
    /** The use of each service but the beds and the places, under its name in lower case. */
    private static final Map<Service, Parameter<Double>> USES = createUses();
    /** The needs. */
    private static final Parameter<Configuration> USES_KEY = SCHEMA.object("needs", SERVED)
                                                                   .description("Use of each service in a day.")
                                                                   .required();
    /** The file of the game. */
    private static final ResourceKey FILE = new ResourceKey("town/town.json");

    /**
     * Create the rules.
     */
    public TownRules
    {
        buildings = Map.copyOf(buildings);
        needs = Map.copyOf(needs);
    }

    /**
     * Load the rules of the game.
     * 
     * @param resources The game resources.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is invalid.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     */
    public static TownRules load(Resources resources)
    {
        return read(resources.readJson(FILE, new JsonReader()));
    }

    /**
     * Read the rules.
     * 
     * @param root The content of the file.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    public static TownRules read(JsonValue root)
    {
        final Configuration file = new Configuration(root.asObject());
        HEADER.read(file);
        final int road = ROAD_PRICE.readInt(file);
        final int roadDays = ROAD_DAYS.readInt(file);
        final Map<StructureType, Building> buildings = new EnumMap<>(StructureType.class);
        TYPES.forEach((type, member) ->
        {
            final Configuration building = member.read(file);
            buildings.put(type,
                          new Building(PRICE.readInt(building),
                                       CAPACITY.readInt(building),
                                       RENT.readDouble(building),
                                       DAYS.readInt(building)));
        });
        final Configuration uses = USES_KEY.read(file);
        final Map<Service, Double> needs = new EnumMap<>(Service.class);
        USES.forEach((service, member) -> needs.put(service, member.read(uses)));
        file.checkAllRead();
        return new TownRules(road, roadDays, buildings, needs);
    }

    /**
     * Get the rules of a difficulty, from these ones.
     * 
     * @param difficulty How heavily each thing weighs.
     * @return The rules.
     */
    public TownRules weigh(Difficulty difficulty)
    {
        final double factor = difficulty.getFactor(Weight.BUILDING);
        final Map<StructureType, Building> weighed = new EnumMap<>(StructureType.class);
        buildings.forEach((type, building) -> weighed.put(type,
                                                          new Building((int) Math.round(building.price() * factor),
                                                                       building.capacity(),
                                                                       building.rent(),
                                                                       building.days())));
        return new TownRules(Math.round(road * factor), roadDays, weighed, needs);
    }

    /**
     * Declare the buildings.
     * 
     * @return The members.
     */
    private static Map<StructureType, Parameter<Configuration>> createTypes()
    {
        final Map<StructureType, Parameter<Configuration>> types = new EnumMap<>(StructureType.class);
        for (final StructureType type : StructureType.values())
        {
            if (!type.isLandmark())
            {
                types.put(type, SCHEMA.object(type.getName(), BUILDING).description("This building.").required());
            }
        }
        return types;
    }

    /**
     * Declare the needs.
     * 
     * @return The members.
     */
    private static Map<Service, Parameter<Double>> createUses()
    {
        final Map<Service, Parameter<Double>> uses = new EnumMap<>(Service.class);
        for (final Service service : Service.values())
        {
            if (service != Service.BEDS && service != Service.PLACES)
            {
                uses.put(service,
                         SERVED.real(service.name().toLowerCase(Locale.ENGLISH))
                              .description("Use of this service by each person it is for.")
                              .min(0.0)
                              .required());
            }
        }
        return uses;
    }

    /**
     * Get the price of a building.
     * 
     * @param type Its type.
     * @return The price, in Flakes, 0 for a landmark.
     */
    public long getPrice(StructureType type)
    {
        return type.isLandmark() ? 0 : buildings.get(type).price();
    }

    /**
     * What a type of building is.
     * 
     * @param price What the resort pays to have it, in Flakes: its owners pay the rest.
     * @param capacity The people it can take.
     * @param rent What a bed brings to the resort for a night, in Flakes.
     * @param days The days its works last.
     */
    public record Building(int price, int capacity, double rent, int days)
    {
        // Values only.
    }
}
