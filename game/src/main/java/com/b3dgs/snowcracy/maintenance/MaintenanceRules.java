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
package com.b3dgs.snowcracy.maintenance;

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
import com.b3dgs.snowcracy.resort.LiftType;

/**
 * How long the lifts last between two overhauls, and how often they break down, read from a file.
 * 
 * @param idle The days of life an open day takes from a lift nobody uses.
 * @param busy The days of life an open day takes from a lift that is always full.
 * @param oldest The most of its life a lift already there at the start has used, from 0 to 1.
 * @param chance The chance that a new lift breaks down on an open day, from 0 to 1.
 * @param aging What the wear adds to this chance: 4 makes it 5 times higher at the end of the life.
 * @param serious The part of the breakdowns with a long repair at the end of the life, from 0 to 1. A new lift has half
 *            of it.
 * @param brief The most days of a short repair.
 * @param shortest The least days of a long repair.
 * @param longest The most days of a long repair.
 * @param lives The open days each type of lift runs between two overhauls.
 */
public record MaintenanceRules(double idle,
                               double busy,
                               double oldest,
                               double chance,
                               double aging,
                               double serious,
                               int brief,
                               int shortest,
                               int longest,
                               Map<LiftType, Double> lives)
{
    /** The format of the file. */
    public static final String FORMAT = "game.maintenance";
    /** The members of the file. */
    public static final Schema SCHEMA = new Schema();
    /** The kind and the version of the file. */
    private static final FormatHeader HEADER = SCHEMA.header(FORMAT, 1);
    /** The members of the lives. */
    private static final Schema LIVES_SCHEMA = new Schema();
    /** The life of each type of lift, under its name in lower case. */
    private static final Map<LiftType, Parameter<Double>> LIVES_KEYS = createLives();
    /** The wear of a lift nobody uses. */
    private static final Parameter<Double> IDLE_KEY = SCHEMA.real("idle")
                                                            .description("Wear of a day with an empty lift.")
                                                            .min(0.0)
                                                            .required();
    /** The wear of a lift that is always full. */
    private static final Parameter<Double> BUSY_KEY = SCHEMA.real("busy")
                                                            .description("Wear of a day with a full lift.")
                                                            .min(0.0)
                                                            .required();
    /** The most a lift there at the start has used. */
    private static final Parameter<Double> OLDEST_KEY = SCHEMA.real("oldest")
                                                              .description("Most used by a lift there at the start.")
                                                              .min(0.0)
                                                              .max(1.0)
                                                              .required();
    /** The chance of a breakdown. */
    private static final Parameter<Double> CHANCE_KEY = SCHEMA.real("chance")
                                                              .description("Chance that a new lift breaks down.")
                                                              .min(0.0)
                                                              .max(1.0)
                                                              .required();
    /** What the wear adds to the chance. */
    private static final Parameter<Double> AGING_KEY = SCHEMA.real("aging")
                                                             .description("What the wear adds to this chance.")
                                                             .min(0.0)
                                                             .required();
    /** The part of the long repairs. */
    private static final Parameter<Double> SERIOUS_KEY = SCHEMA.real("serious")
                                                               .description("Part of long repairs, once worn.")
                                                               .min(0.0)
                                                               .max(1.0)
                                                               .required();
    /** The most days of a short repair. */
    private static final Parameter<Integer> BRIEF_KEY = SCHEMA.integer("brief")
                                                              .description("Most days of a short repair.")
                                                              .min(1)
                                                              .required();
    /** The least days of a long repair. */
    private static final Parameter<Integer> SHORTEST_KEY = SCHEMA.integer("shortest")
                                                                 .description("Least days of a long repair.")
                                                                 .min(1)
                                                                 .required();
    /** The most days of a long repair. */
    private static final Parameter<Integer> LONGEST_KEY = SCHEMA.integer("longest")
                                                                .description("Most days of a long repair.")
                                                                .min(1)
                                                                .required();
    /** The life of the lifts. */
    private static final Parameter<Configuration> LIVES_KEY = SCHEMA.object("lives", LIVES_SCHEMA)
                                                                    .description("Open days between two overhauls.")
                                                                    .required();

    /**
     * Create the rules.
     */
    public MaintenanceRules
    {
        lives = Map.copyOf(lives);
    }

    /**
     * Read the rules.
     * 
     * @param root The content of the file.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    public static MaintenanceRules read(JsonValue root)
    {
        final Configuration file = new Configuration(root.asObject());
        HEADER.read(file);
        final Configuration members = LIVES_KEY.read(file);
        final Map<LiftType, Double> lives = new EnumMap<>(LiftType.class);
        LIVES_KEYS.forEach((type, life) -> lives.put(type, life.read(members)));
        final int shortest = SHORTEST_KEY.readInt(file);
        final int longest = LONGEST_KEY.readInt(file);
        if (longest < shortest)
        {
            throw file.createError(LONGEST_KEY.getName(), "Less than the least days");
        }
        final MaintenanceRules rules = new MaintenanceRules(IDLE_KEY.readDouble(file),
                                                            BUSY_KEY.readDouble(file),
                                                            OLDEST_KEY.readDouble(file),
                                                            CHANCE_KEY.readDouble(file),
                                                            AGING_KEY.readDouble(file),
                                                            SERIOUS_KEY.readDouble(file),
                                                            BRIEF_KEY.readInt(file),
                                                            shortest,
                                                            longest,
                                                            lives);
        file.checkAllRead();
        return rules;
    }

    /**
     * Declare the life of each type of lift.
     * 
     * @return The members.
     */
    private static Map<LiftType, Parameter<Double>> createLives()
    {
        final Map<LiftType, Parameter<Double>> members = new EnumMap<>(LiftType.class);
        for (final LiftType type : LiftType.values())
        {
            members.put(type,
                        LIVES_SCHEMA.real(type.name().toLowerCase(Locale.ENGLISH))
                                    .description("Open days it runs before its overhaul.")
                                    .min(1.0)
                                    .required());
        }
        return members;
    }

    /**
     * Get the rules of a difficulty.
     * 
     * @param difficulty How heavily each thing weighs.
     * @return The rules, with more or fewer breakdowns, and lifts that wear faster or slower.
     */
    public MaintenanceRules weigh(Difficulty difficulty)
    {
        final double wear = difficulty.getFactor(Weight.WEAR);
        return new MaintenanceRules(idle * wear,
                                    busy * wear,
                                    oldest,
                                    Math.min(1, chance * difficulty.getFactor(Weight.BREAKDOWNS)),
                                    aging,
                                    serious,
                                    brief,
                                    shortest,
                                    longest,
                                    lives);
    }

    /**
     * Get the open days a lift runs between two overhauls.
     * 
     * @param type The type of the lift.
     * @return The days.
     */
    public double getLife(LiftType type)
    {
        return lives.get(type).doubleValue();
    }

    /**
     * Get the wear of an open day.
     * 
     * @param use How full the lift is, from 0 to 1.
     * @return The days of life it takes.
     */
    double getWear(double use)
    {
        return idle + (busy - idle) * use;
    }

    /**
     * Get the chance that a lift breaks down on an open day.
     * 
     * @param used The part of its life it has used, over 1 when its overhaul is late.
     * @return The chance, from 0 to 1.
     */
    double getChance(double used)
    {
        return Math.min(1, chance * (1 + aging * used * used));
    }

    /**
     * Get the chance that a breakdown needs a long repair.
     * 
     * @param used The part of its life the lift has used, over 1 when its overhaul is late.
     * @return The chance, from 0 to 1.
     */
    double getSerious(double used)
    {
        return Math.min(1, serious * (1 + used) / 2);
    }
}
