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
package com.b3dgs.snowcracy.road;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.FormatHeader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.difficulty.Weight;
import com.b3dgs.snowcracy.weather.Sky;
import com.b3dgs.snowcracy.weather.Weather;

/**
 * What the road, the car parks away from the town and the shuttles follow, read from a file.
 * 
 * @param traffic How the cars fill the road.
 * @param snow The snow of a day from which the road is snowy, in millimeters of water.
 * @param heavy The snow of a day the ploughs cannot keep up with, in millimeters of water.
 * @param states What each state of the road does.
 * @param parks The car parks away from the town.
 * @param shuttle The shuttles.
 * @param step The visitors a car park grows by.
 * @param walk The longest walk from a car park of the town to the lifts, in cells of the town.
 * @param reach The longest walk from the car park on the heights to a lift, in meters.
 */
public record RoadRules(TrafficRule traffic,
                        double snow,
                        double heavy,
                        Map<RoadState, StateRule> states,
                        Map<CarPark, CarParkRule> parks,
                        ShuttleRule shuttle,
                        int step,
                        double walk,
                        double reach)
{
    /** The format of the file. */
    public static final String FORMAT = "game.road";
    /** The members of the file. */
    public static final Schema SCHEMA = new Schema();
    /** The kind and the version of the file. */
    private static final FormatHeader HEADER = SCHEMA.header(FORMAT, 1);
    /** The members of the states. */
    private static final Schema STATE_SCHEMA = new Schema();
    /** The members of the car parks. */
    private static final Schema PARK_SCHEMA = new Schema();
    /** The traffic. */
    private static final Parameter<Configuration> TRAFFIC_KEY = SCHEMA.object("traffic", TrafficRule.SCHEMA)
                                                                      .description("How the cars fill the road.")
                                                                      .required();
    /** The snow of a snowy road. */
    private static final Parameter<Double> SNOW_KEY = SCHEMA.real("snow")
                                                            .description("Snow of a snowy road, in mm of water.")
                                                            .min(0.0)
                                                            .required();
    /** The snow of a road under heavy snow. */
    private static final Parameter<Double> HEAVY_KEY = SCHEMA.real("heavy")
                                                             .description("Snow the ploughs cannot clear, in mm.")
                                                             .min(0.0)
                                                             .required();
    /** Each state, under its name in lower case. */
    private static final Map<RoadState, Parameter<Configuration>> STATE_KEYS = createStates();
    /** The states. */
    private static final Parameter<Configuration> STATES_KEY = SCHEMA.object("states", STATE_SCHEMA)
                                                                     .description("What each state of the road does.")
                                                                     .required();
    /** Each car park, under its name in lower case. */
    private static final Map<CarPark, Parameter<Configuration>> PARK_KEYS = createParks();
    /** The car parks. */
    private static final Parameter<Configuration> PARKS_KEY = SCHEMA.object("parks", PARK_SCHEMA)
                                                                    .description("Car parks away from the town.")
                                                                    .required();
    /** The shuttles. */
    private static final Parameter<Configuration> SHUTTLE_KEY = SCHEMA.object("shuttle", ShuttleRule.SCHEMA)
                                                                      .description("The shuttles to the lifts.")
                                                                      .required();
    /** The growth of a car park. */
    private static final Parameter<Integer> STEP_KEY = SCHEMA.integer("step")
                                                             .description("Visitors a car park grows by.")
                                                             .min(1)
                                                             .required();
    /** The longest walk in the town. */
    private static final Parameter<Double> WALK_KEY = SCHEMA.real("walk")
                                                            .description("Longest walk in the town, in cells.")
                                                            .min(0.0)
                                                            .required();
    /** The longest walk on the heights. */
    private static final Parameter<Double> REACH_KEY = SCHEMA.real("reach")
                                                             .description("Longest walk on the heights, in m.")
                                                             .min(0.0)
                                                             .required();

    /**
     * Create the rules.
     */
    public RoadRules
    {
        states = Map.copyOf(states);
        parks = Map.copyOf(parks);
    }

    /**
     * Read the rules.
     * 
     * @param root The file.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If it is invalid.
     */
    public static RoadRules read(JsonValue root)
    {
        final Configuration file = new Configuration(root.asObject());
        HEADER.read(file);
        final Configuration states = STATES_KEY.read(file);
        final Map<RoadState, StateRule> stateRules = new EnumMap<>(RoadState.class);
        STATE_KEYS.forEach((state, member) -> stateRules.put(state, StateRule.read(member.read(states))));
        final Configuration parks = PARKS_KEY.read(file);
        final Map<CarPark, CarParkRule> parkRules = new EnumMap<>(CarPark.class);
        PARK_KEYS.forEach((park, member) -> parkRules.put(park, CarParkRule.read(member.read(parks))));
        final RoadRules rules = new RoadRules(TrafficRule.read(TRAFFIC_KEY.read(file)),
                                              SNOW_KEY.readDouble(file),
                                              HEAVY_KEY.readDouble(file),
                                              stateRules,
                                              parkRules,
                                              ShuttleRule.read(SHUTTLE_KEY.read(file)),
                                              STEP_KEY.readInt(file),
                                              WALK_KEY.readDouble(file),
                                              REACH_KEY.readDouble(file));
        file.checkAllRead();
        return rules;
    }

    /**
     * Declare the states.
     * 
     * @return The member of each one.
     */
    private static Map<RoadState, Parameter<Configuration>> createStates()
    {
        final Map<RoadState, Parameter<Configuration>> members = new EnumMap<>(RoadState.class);
        for (final RoadState state : RoadState.values())
        {
            members.put(state,
                        STATE_SCHEMA.object(state.name().toLowerCase(Locale.ENGLISH), StateRule.SCHEMA)
                                     .description("The road in this state.")
                                     .required());
        }
        return members;
    }

    /**
     * Declare the car parks.
     * 
     * @return The member of each one.
     */
    private static Map<CarPark, Parameter<Configuration>> createParks()
    {
        final Map<CarPark, Parameter<Configuration>> members = new EnumMap<>(CarPark.class);
        for (final CarPark park : CarPark.values())
        {
            members.put(park,
                        PARK_SCHEMA.object(park.getName(), CarParkRule.SCHEMA)
                                    .description("The car park there.")
                                    .required());
        }
        return members;
    }

    /**
     * Get the rules of a difficulty, from these ones.
     * 
     * @param difficulty The difficulty.
     * @return The rules.
     */
    public RoadRules weigh(Difficulty difficulty)
    {
        final double weight = difficulty.getFactor(Weight.ROAD);
        final double building = difficulty.getFactor(Weight.BUILDING);
        final Map<RoadState, StateRule> weighedStates = new EnumMap<>(RoadState.class);
        states.forEach((state, rule) -> weighedStates.put(state, rule.weigh(weight)));
        final Map<CarPark, CarParkRule> weighedParks = new EnumMap<>(CarPark.class);
        parks.forEach((park, rule) -> weighedParks.put(park, rule.weigh(building)));
        return new RoadRules(traffic.weigh(weight),
                             snow,
                             heavy,
                             weighedStates,
                             weighedParks,
                             shuttle.weigh(difficulty.getFactor(Weight.RUNNING)),
                             step,
                             walk,
                             reach);
    }

    /**
     * Get what the weather does to the road on a day.
     * 
     * @param weather The weather.
     * @param altitude The altitude of the town, in meters.
     * @return The state of the road.
     */
    public RoadState getState(Weather weather, double altitude)
    {
        final double fallen = weather.sky().isWet() ? weather.getWater(altitude) * weather.getSnowShare(altitude) : 0;
        if (fallen < snow)
        {
            return RoadState.CLEAR;
        }
        // The wind brings the snow back behind the ploughs.
        return fallen >= heavy || weather.sky() == Sky.STORM ? RoadState.BURIED : RoadState.SNOWY;
    }

    /**
     * Get the price of some places of a car park.
     * 
     * @param park The car park.
     * @param places The visitors whose cars they take.
     * @return The price, in Flakes.
     */
    public long getPrice(CarPark park, int places)
    {
        return Math.round(parks.get(park).price() * places);
    }

    /**
     * Get how long the works of some places of a car park last.
     * 
     * @param park The car park.
     * @param places The visitors whose cars they take.
     * @return The days, one at least.
     */
    int getDays(CarPark park, int places)
    {
        return Math.max(1, (int) Math.ceil(parks.get(park).days() * places));
    }
}
