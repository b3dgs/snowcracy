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

/**
 * What the visitors do with a snowpark.
 * 
 * @param skis The share of each level on skis who like to ride there.
 * @param boards The share of each level on a snowboard who like to ride there.
 * @param pleasure The part of what is wrong that a perfect park makes a rider forget.
 * @param missing The opinion left to a rider who finds no room at all.
 * @param risk What riding adds to the danger of the runs.
 * @param draw What a perfect park adds to those who think of coming.
 */
public record Riding(Map<SkiLevel, Double> skis,
                     Map<SkiLevel, Double> boards,
                     double pleasure,
                     double missing,
                     double risk,
                     double draw)
{
    /** The members of the file. */
    static final Schema SCHEMA = new Schema();
    /** The least opinion. */
    private static final double LEAST = 0.05;
    /** The most danger. */
    private static final double MOST_RISK = 10;
    /** The riders on skis. */
    private static final EnumTable<SkiLevel> SKIS_TABLE =
        new EnumTable<>(SkiLevel.class, "Share of this level on skis who like the snowpark.");
    /** The riders on skis. */
    private static final Parameter<Configuration> SKIS_KEY =
        SKIS_TABLE.declare(SCHEMA, "skis", "The share of each level on skis who like the snowpark.");
    /** The riders on a snowboard. */
    private static final EnumTable<SkiLevel> BOARDS_TABLE =
        new EnumTable<>(SkiLevel.class, "Share of this level on a snowboard who like the snowpark.");
    /** The riders on a snowboard. */
    private static final Parameter<Configuration> BOARDS_KEY =
        BOARDS_TABLE.declare(SCHEMA, "boards", "The share of each level on a snowboard who like the snowpark.");
    /** The pleasure of a park. */
    private static final Parameter<Double> PLEASURE_KEY = SCHEMA.real("pleasure")
                                                                .description("Part of the loss a park gives back.")
                                                                .min(0.0)
                                                                .max(1.0)
                                                                .required();
    /** The opinion left without room. */
    private static final Parameter<Double> MISSING_KEY = SCHEMA.real("missing")
                                                               .description("Opinion left with no room in the park.")
                                                               .min(LEAST)
                                                               .max(1.0)
                                                               .required();
    /** The danger of a park. */
    private static final Parameter<Double> RISK_KEY = SCHEMA.real("risk")
                                                            .description("Danger riding adds to the one of the runs.")
                                                            .min(0.0)
                                                            .max(MOST_RISK)
                                                            .required();
    /** What draws people. */
    private static final Parameter<Double> DRAW_KEY = SCHEMA.real("draw")
                                                            .description("Share of visitors a perfect park adds.")
                                                            .min(0.0)
                                                            .max(1.0)
                                                            .required();

    /**
     * Create the rules.
     */
    public Riding
    {
        skis = Map.copyOf(skis);
        boards = Map.copyOf(boards);
    }

    /**
     * Read the rules.
     * 
     * @param file The object.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    static Riding read(Configuration file)
    {
        return new Riding(SKIS_TABLE.read(SKIS_KEY.read(file)),
                          BOARDS_TABLE.read(BOARDS_KEY.read(file)),
                          PLEASURE_KEY.readDouble(file),
                          MISSING_KEY.readDouble(file),
                          RISK_KEY.readDouble(file),
                          DRAW_KEY.readDouble(file));
    }

    /**
     * Get the chance somebody likes to ride in a park.
     * 
     * @param level How well they ski.
     * @param boarder <code>true</code> on a snowboard, <code>false</code> on skis.
     * @return The chance, from 0 to 1.
     */
    double getChance(SkiLevel level, boolean boarder)
    {
        return (boarder ? boards : skis).get(level).doubleValue();
    }
}
