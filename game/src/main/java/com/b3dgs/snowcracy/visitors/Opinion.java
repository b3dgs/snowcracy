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

import java.util.EnumMap;
import java.util.Map;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.difficulty.Weight;
import com.b3dgs.snowcracy.weather.Sky;
import com.b3dgs.snowcracy.weather.SnowQuality;

/**
 * What the visitors think of their days.
 * 
 * @param patience The queue that halves the opinion of the lifts, in minutes.
 * @param closed The opinion of a day with nothing open, from 0 to 1.
 * @param start The reputation at the start, from 0 to 100.
 * @param memory The people who leave before the reputation is mostly theirs.
 * @param accidents The accidents of 1000 skiers in a day on runs that fit them.
 * @param rough What is left of the opinion of the snow on a run not groomed or with little snow, from 0 to 1.
 * @param weights The weight of each concern.
 * @param snows The opinion of each snow, from 0 to 1.
 * @param skies The opinion of each sky, from 0 to 1.
 * @param gear What the equipment changes.
 * @param school What the ski school changes.
 */
public record Opinion(double patience,
                      double closed,
                      double start,
                      double memory,
                      double accidents,
                      double rough,
                      Map<Concern, Double> weights,
                      Map<SnowQuality, Double> snows,
                      Map<Sky, Double> skies,
                      GearOpinion gear,
                      SchoolOpinion school)
{
    /** The members of the file. */
    static final Schema SCHEMA = new Schema();
    /** The least of a divider. */
    private static final double LEAST = 0.1;
    /** The skiers of the rate of accidents. */
    private static final double THOUSAND = 1000;
    /** The queue that halves the opinion of the lifts, in minutes. */
    private static final Parameter<Double> PATIENCE_KEY = SCHEMA.real("patience")
                                                                .description("Queue that halves the opinion, in min.")
                                                                .min(LEAST)
                                                                .required();
    /** The opinion of a day with nothing open, from 0 to 1. */
    private static final Parameter<Double> CLOSED_KEY = SCHEMA.real("closed")
                                                              .description("Opinion of a day with nothing open.")
                                                              .min(0.0)
                                                              .max(1.0)
                                                              .required();
    /** The reputation at the start, from 0 to 100. */
    private static final Parameter<Double> START_KEY = SCHEMA.real("start")
                                                             .description("Reputation at the start, from 0 to 100.")
                                                             .min(0.0)
                                                             .max(100.0)
                                                             .required();
    /** The people who leave before the reputation is mostly theirs. */
    private static final Parameter<Double> MEMORY_KEY = SCHEMA.real("memory")
                                                              .description("People who leave to change the reputation.")
                                                              .min(1.0)
                                                              .required();
    /** The accidents of 1000 skiers in a day on runs that fit them. */
    private static final Parameter<Double> ACCIDENTS_KEY = SCHEMA.real("accidents")
                                                                 .description("Accidents of 1000 skiers in a day.")
                                                                 .min(0.0)
                                                                 .max(THOUSAND)
                                                                 .required();
    /** What is left of the opinion of the snow on a run not groomed or with little snow. */
    private static final Parameter<Double> ROUGH_KEY = SCHEMA.real("rough")
                                                             .description("Opinion left on a run in bad state.")
                                                             .min(0.0)
                                                             .max(1.0)
                                                             .required();
    /** The numbers of the member below. */
    private static final EnumTable<Concern> WEIGHTS_TABLE = new EnumTable<>(Concern.class,
                                                                            "Weight in the opinion of a day.");
    /** The weight of each concern. */
    private static final Parameter<Configuration> WEIGHTS_KEY =
        WEIGHTS_TABLE.declare(SCHEMA, "weights", "The weight of each concern.");
    /** The numbers of the member below. */
    private static final EnumTable<SnowQuality> SNOWS_TABLE = new EnumTable<>(SnowQuality.class,
                                                                              "Opinion of this snow.");
    /** The opinion of each snow, from 0 to 1. */
    private static final Parameter<Configuration> SNOWS_KEY =
        SNOWS_TABLE.declare(SCHEMA, "snows", "The opinion of each snow, from 0 to 1.");
    /** The numbers of the member below. */
    private static final EnumTable<Sky> SKIES_TABLE = new EnumTable<>(Sky.class,
                                                                      "Opinion of this sky.");
    /** The opinion of each sky, from 0 to 1. */
    private static final Parameter<Configuration> SKIES_KEY =
        SKIES_TABLE.declare(SCHEMA, "skies", "The opinion of each sky, from 0 to 1.");
    /** What the equipment changes. */
    private static final Parameter<Configuration> GEAR_KEY = SCHEMA.object("gear", GearOpinion.SCHEMA)
                                                                   .description("What the equipment changes.")
                                                                   .required();

    /** What the ski school changes. */
    private static final Parameter<Configuration> SCHOOL_KEY = SCHEMA.object("school", SchoolOpinion.SCHEMA)
                                                                     .description("What the ski school changes.")
                                                                     .required();

    /**
     * Create the rules.
     */
    public Opinion
    {
        weights = Map.copyOf(weights);
        snows = Map.copyOf(snows);
        skies = Map.copyOf(skies);
    }

    /**
     * Read the rules.
     * 
     * @param file The object.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    static Opinion read(Configuration file)
    {
        return new Opinion(PATIENCE_KEY.readDouble(file),
                           CLOSED_KEY.readDouble(file),
                           START_KEY.readDouble(file),
                           MEMORY_KEY.readDouble(file),
                           ACCIDENTS_KEY.readDouble(file),
                           ROUGH_KEY.readDouble(file),
                           WEIGHTS_TABLE.read(WEIGHTS_KEY.read(file)),
                           SNOWS_TABLE.read(SNOWS_KEY.read(file)),
                           SKIES_TABLE.read(SKIES_KEY.read(file)),
                           GearOpinion.read(GEAR_KEY.read(file)),
                           SchoolOpinion.read(SCHOOL_KEY.read(file)));
    }

    /**
     * Get the opinion of a difficulty.
     * 
     * @param difficulty How heavily each thing weighs.
     * @return The opinion, where what is wrong counts more or less, with more or fewer accidents.
     */
    Opinion weigh(Difficulty difficulty)
    {
        final double factor = difficulty.getFactor(Weight.DEMANDS);
        final Map<Concern, Double> weighed = new EnumMap<>(Concern.class);
        weights.forEach((concern, weight) -> weighed.put(concern, Double.valueOf(weight.doubleValue() * factor)));
        return new Opinion(patience,
                           closed,
                           start,
                           memory,
                           accidents * difficulty.getFactor(Weight.ACCIDENTS),
                           rough,
                           weighed,
                           snows,
                           skies,
                           gear,
                           school);
    }
}
