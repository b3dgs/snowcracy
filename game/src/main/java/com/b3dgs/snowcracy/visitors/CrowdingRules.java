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
package com.b3dgs.snowcracy.visitors;

import java.util.Map;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.snowcracy.resort.Grade;

/**
 * How many skiers the runs suit, and what too many of them change.
 * 
 * @param width The width of a run, in meters.
 * @param comfort The most skiers on a run of each grade without being too close, by hectare.
 * @param risk The accidents added when there are twice as many people as a place suits, 1 for twice as many accidents.
 * @param most The most the accidents are multiplied by.
 */
public record CrowdingRules(double width, Map<Grade, Double> comfort, double risk, double most)
{
    /** The members of the file. */
    static final Schema SCHEMA = new Schema();
    /** The most skiers by hectare. */
    private static final double DENSEST = 1000;
    /** The square meters of a hectare. */
    private static final double HECTARE = 10000;
    /** The width of a run. */
    private static final Parameter<Double> WIDTH_KEY = SCHEMA.real("width")
                                                             .description("Width of a run, in meters.")
                                                             .min(1.0)
                                                             .required();
    /** The skiers a run suits. */
    private static final EnumTable<Grade> COMFORT_TABLE =
        new EnumTable<>(Grade.class, "Most skiers by hectare on a run of this grade, not too close.", DENSEST);
    /** The skiers a run suits. */
    private static final Parameter<Configuration> COMFORT_KEY =
        COMFORT_TABLE.declare(SCHEMA, "comfort", "The most skiers by hectare on the runs of each grade.");
    /** The accidents added. */
    private static final Parameter<Double> RISK_KEY = SCHEMA.real("risk")
                                                            .description("Accidents added by twice too many people.")
                                                            .min(0.0)
                                                            .required();
    /** The most accidents. */
    private static final Parameter<Double> MOST_KEY = SCHEMA.real("most")
                                                            .description("Most the accidents are multiplied by.")
                                                            .min(1.0)
                                                            .required();

    /**
     * Create the rules.
     */
    public CrowdingRules
    {
        comfort = Map.copyOf(comfort);
    }

    /**
     * Read the rules.
     * 
     * @param file The object.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    static CrowdingRules read(Configuration file)
    {
        return new CrowdingRules(WIDTH_KEY.readDouble(file),
                                 COMFORT_TABLE.read(COMFORT_KEY.read(file)),
                                 RISK_KEY.readDouble(file),
                                 MOST_KEY.readDouble(file));
    }

    /**
     * Get how close the skiers of a run are.
     * 
     * @param skiers The skiers on each meter of its length.
     * @return The skiers by hectare.
     */
    double getDensity(double skiers)
    {
        return skiers / width * HECTARE;
    }

    /**
     * Get what the people of a place multiply its accidents by.
     * 
     * @param load Its people against those it suits, 1 when it is just full.
     * @return 1 as long as it is not too crowded.
     */
    double getDanger(double load)
    {
        return Math.min(most, 1 + risk * Math.max(0, load - 1));
    }
}
