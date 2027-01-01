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
package com.b3dgs.snowcracy.operation;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.FormatHeader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.snowcracy.resort.BlastLine;
import com.b3dgs.snowcracy.resort.CannonLine;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.NordicTrail;
import com.b3dgs.snowcracy.resort.Run;

/**
 * How many days the works on the mountain last, read from a file.
 * 
 * @param longest The most days of a work.
 * @param cable The days each kilometer of a lift adds.
 * @param path The days of a path between two resorts.
 * @param lifts The days of the shortest lift of each type.
 * @param run The days of a run.
 * @param route The days of a ski route, which is only marked.
 * @param trail The days of a cross-country ski trail.
 * @param cannons The days of a line of snow cannons.
 * @param blast The days of a blasting line.
 */
public record WorkRules(int longest,
                        double cable,
                        int path,
                        Map<LiftType, Double> lifts,
                        Duration run,
                        Duration route,
                        Duration trail,
                        Duration cannons,
                        Duration blast)
{
    /** The format of the file. */
    public static final String FORMAT = "game.works";
    /** The members of the file. */
    public static final Schema SCHEMA = new Schema();
    /** The kind and the version of the file. */
    private static final FormatHeader HEADER = SCHEMA.header(FORMAT, 1);
    /** The members of the lifts. */
    private static final Schema LIFTS_SCHEMA = new Schema();
    /** The meters in a kilometer. */
    private static final double KILOMETER = 1000;
    /** The days of each type of lift, under its name in lower case. */
    private static final Map<LiftType, Parameter<Double>> LIFTS_KEYS = createLifts();
    /** The most days of a work. */
    private static final Parameter<Integer> LONGEST_KEY = SCHEMA.integer("longest")
                                                                .description("Most days of a work.")
                                                                .min(1)
                                                                .required();
    /** The days of a kilometer of a lift. */
    private static final Parameter<Double> CABLE_KEY = SCHEMA.real("cable")
                                                             .description("Days each km of a lift adds.")
                                                             .min(0.0)
                                                             .required();
    /** The days of a path. */
    private static final Parameter<Integer> PATH_KEY = SCHEMA.integer("path")
                                                             .description("Days of a path between two resorts.")
                                                             .min(1)
                                                             .required();
    /** The lifts. */
    private static final Parameter<Configuration> LIFTS_KEY = SCHEMA.object("lifts", LIFTS_SCHEMA)
                                                                    .description("Days of the shortest lifts.")
                                                                    .required();
    /** The runs. */
    private static final Parameter<Configuration> RUN_KEY = SCHEMA.object("run", Duration.SCHEMA)
                                                                  .description("Days of a run.")
                                                                  .required();
    /** The ski routes. */
    private static final Parameter<Configuration> ROUTE_KEY = SCHEMA.object("route", Duration.SCHEMA)
                                                                    .description("Days of a ski route.")
                                                                    .required();
    /** The cross-country ski trails. */
    private static final Parameter<Configuration> TRAIL_KEY = SCHEMA.object("trail", Duration.SCHEMA)
                                                                    .description("Days of a cross-country ski trail.")
                                                                    .required();
    /** The snow cannons. */
    private static final Parameter<Configuration> CANNONS_KEY = SCHEMA.object("cannons", Duration.SCHEMA)
                                                                      .description("Days of a line of snow cannons.")
                                                                      .required();
    /** The blasting lines. */
    private static final Parameter<Configuration> BLAST_KEY = SCHEMA.object("blast", Duration.SCHEMA)
                                                                    .description("Days of a blasting line.")
                                                                    .required();

    /**
     * Create the rules.
     */
    public WorkRules
    {
        lifts = Map.copyOf(lifts);
    }

    /**
     * Read the rules.
     * 
     * @param root The content of the file.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    public static WorkRules read(JsonValue root)
    {
        final Configuration file = new Configuration(root.asObject());
        HEADER.read(file);
        final Configuration members = LIFTS_KEY.read(file);
        final Map<LiftType, Double> lifts = new EnumMap<>(LiftType.class);
        LIFTS_KEYS.forEach((type, days) -> lifts.put(type, days.read(members)));
        final WorkRules rules = new WorkRules(LONGEST_KEY.readInt(file),
                                              CABLE_KEY.readDouble(file),
                                              PATH_KEY.readInt(file),
                                              lifts,
                                              Duration.read(RUN_KEY.read(file)),
                                              Duration.read(ROUTE_KEY.read(file)),
                                              Duration.read(TRAIL_KEY.read(file)),
                                              Duration.read(CANNONS_KEY.read(file)),
                                              Duration.read(BLAST_KEY.read(file)));
        file.checkAllRead();
        return rules;
    }

    /**
     * Declare the days of each type of lift.
     * 
     * @return The members.
     */
    private static Map<LiftType, Parameter<Double>> createLifts()
    {
        final Map<LiftType, Parameter<Double>> members = new EnumMap<>(LiftType.class);
        for (final LiftType type : LiftType.values())
        {
            members.put(type,
                        LIFTS_SCHEMA.real(type.name().toLowerCase(Locale.ENGLISH))
                                    .description("Days of the shortest one.")
                                    .min(0.0)
                                    .required());
        }
        return members;
    }

    /**
     * Get the days of a lift, or of a cable car between two resorts.
     * 
     * @param type Its type.
     * @param length Its length, in meters.
     * @return The days.
     */
    public int getDays(LiftType type, double length)
    {
        return round(lifts.get(type).doubleValue() + cable * length / KILOMETER);
    }

    /**
     * Get the days of a lift.
     * 
     * @param lift The lift.
     * @return The days.
     */
    int getDays(Lift lift)
    {
        return getDays(lift.type(), lift.length());
    }

    /**
     * Get the days of a run.
     * 
     * @param work The run.
     * @return The days.
     */
    int getDays(Run work)
    {
        final Duration duration = work.grade().isRoute() ? route : run;
        return round(duration.getDays(work.profile().length() / KILOMETER));
    }

    /**
     * Get the days of a cross-country ski trail.
     * 
     * @param work The trail.
     * @return The days.
     */
    int getDays(NordicTrail work)
    {
        return round(trail.getDays(work.length() / KILOMETER));
    }

    /**
     * Get how long the works of a blasting line last.
     * 
     * @param work The line.
     * @return The days, 1 at least.
     */
    int getDays(BlastLine work)
    {
        return round(blast.getDays(work.length() / KILOMETER));
    }

    /**
     * Get the days of a line of snow cannons.
     * 
     * @param line The cannons.
     * @return The days.
     */
    int getDays(CannonLine line)
    {
        return round(cannons.getDays(line.getCount()));
    }

    /**
     * Get whole days.
     * 
     * @param days The days.
     * @return From 1 to the most days of a work.
     */
    private int round(double days)
    {
        return Math.max(1, (int) Math.min(longest, Math.ceil(days)));
    }
}
