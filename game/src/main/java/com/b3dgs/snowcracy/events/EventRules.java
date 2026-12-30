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
package com.b3dgs.snowcracy.events;

import java.util.EnumMap;
import java.util.Map;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.FormatHeader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.difficulty.Weight;

/**
 * How often events happen in a winter, and how each of them goes, read from a file.
 * 
 * @param chance The chance that one happens on a day of winter without any, from 0 to 1.
 * @param rest The days without a new one after the end of one.
 * @param answer The days the player has to answer to what is proposed.
 * @param memory How many events happen before the same one can come back.
 * @param steep The slope of the runs the avalanches threaten, in percent.
 * @param types How each type goes.
 */
public record EventRules(double chance,
                         int rest,
                         int answer,
                         int memory,
                         double steep,
                         Map<EventType, EventRule> types)
{
    /** The format of the file. */
    public static final String FORMAT = "game.events";
    /** The members of the file. */
    public static final Schema SCHEMA = new Schema();
    /** The kind and the version of the file. */
    private static final FormatHeader HEADER = SCHEMA.header(FORMAT, 1);
    /** The members of the types. */
    private static final Schema TYPES_SCHEMA = new Schema();
    /** The rule of each type, under its name in lower case. */
    private static final Map<EventType, Parameter<Configuration>> TYPES_KEYS = createTypes();
    /** The chance. */
    private static final Parameter<Double> CHANCE_KEY = SCHEMA.real("chance")
                                                              .description("Chance of one on a day without any.")
                                                              .min(0.0)
                                                              .max(1.0)
                                                              .required();
    /** The days of rest. */
    private static final Parameter<Integer> REST_KEY = SCHEMA.integer("rest")
                                                             .description("Days without a new one after one.")
                                                             .min(0)
                                                             .required();
    /** The days to answer. */
    private static final Parameter<Integer> ANSWER_KEY = SCHEMA.integer("answer")
                                                               .description("Days to answer to a proposal.")
                                                               .min(1)
                                                               .required();
    /** The events before the same one. */
    private static final Parameter<Integer> MEMORY_KEY = SCHEMA.integer("memory")
                                                               .description("Events before the same one comes back.")
                                                               .min(0)
                                                               .required();
    /** The slope of the avalanches. */
    private static final Parameter<Double> STEEP_KEY = SCHEMA.real("steep")
                                                             .description("Slope avalanches threaten, in percent.")
                                                             .min(0.0)
                                                             .required();
    /** The types. */
    private static final Parameter<Configuration> TYPES_KEY = SCHEMA.object("types", TYPES_SCHEMA)
                                                                    .description("How each type goes.")
                                                                    .required();

    /**
     * Create the rules.
     */
    public EventRules
    {
        types = Map.copyOf(types);
    }

    /**
     * Read the rules.
     * 
     * @param root The content of the file.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    public static EventRules read(JsonValue root)
    {
        final Configuration file = new Configuration(root.asObject());
        HEADER.read(file);
        final Configuration members = TYPES_KEY.read(file);
        final Map<EventType, EventRule> types = new EnumMap<>(EventType.class);
        TYPES_KEYS.forEach((type, rule) -> types.put(type, EventRule.read(rule.read(members))));
        final EventRules rules = new EventRules(CHANCE_KEY.readDouble(file),
                                                REST_KEY.readInt(file),
                                                ANSWER_KEY.readInt(file),
                                                MEMORY_KEY.readInt(file),
                                                STEEP_KEY.readDouble(file),
                                                types);
        file.checkAllRead();
        return rules;
    }

    /**
     * Declare the rule of each type.
     * 
     * @return The members.
     */
    private static Map<EventType, Parameter<Configuration>> createTypes()
    {
        final Map<EventType, Parameter<Configuration>> members = new EnumMap<>(EventType.class);
        for (final EventType type : EventType.values())
        {
            members.put(type,
                        TYPES_SCHEMA.object(type.getMember(), EventRule.SCHEMA)
                                    .description("How it goes.")
                                    .required());
        }
        return members;
    }

    /**
     * Get the rules of a difficulty.
     * 
     * @param difficulty How heavily each thing weighs.
     * @return The rules, with more or fewer events, and troubles that last and cost more or less.
     */
    public EventRules weigh(Difficulty difficulty)
    {
        final double factor = difficulty.getFactor(Weight.TROUBLES);
        final Map<EventType, EventRule> weighed = new EnumMap<>(EventType.class);
        // Only what the player can fight is a trouble.
        types.forEach((type, rule) -> weighed.put(type,
                                                  type.isOffer() || !rule.isActed() ? rule : rule.weigh(factor)));
        return new EventRules(Math.min(1, chance * difficulty.getFactor(Weight.EVENTS)),
                              rest,
                              answer,
                              memory,
                              steep,
                              weighed);
    }

    /**
     * Get how a type goes.
     * 
     * @param type The type.
     * @return The rule.
     */
    public EventRule get(EventType type)
    {
        return types.get(type);
    }
}
