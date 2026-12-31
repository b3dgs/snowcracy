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
import com.b3dgs.snowcracy.weather.SnowQuality;

/**
 * What the equipment changes in the opinion of a day.
 * 
 * @param missing The opinion left to those who find nothing to rent.
 * @param drag The opinion left on a snowboard when all the lifts pull their skiers on the snow.
 * @param snows The opinion left on a snowboard on each snow, against the one on skis.
 */
public record GearOpinion(double missing, double drag, Map<SnowQuality, Double> snows)
{
    /** The members of the file. */
    static final Schema SCHEMA = new Schema();
    /** The least opinion. */
    private static final double LEAST = 0.05;
    /** The opinion left without equipment. */
    private static final Parameter<Double> MISSING_KEY = SCHEMA.real("missing")
                                                               .description("Opinion left with nothing to rent.")
                                                               .min(LEAST)
                                                               .max(1.0)
                                                               .required();
    /** The opinion left on drag lifts. */
    private static final Parameter<Double> DRAG_KEY = SCHEMA.real("drag")
                                                            .description("Opinion left on a board on drag lifts.")
                                                            .min(LEAST)
                                                            .max(1.0)
                                                            .required();
    /** The opinions left on the snows. */
    private static final EnumTable<SnowQuality> SNOWS_TABLE = new EnumTable<>(SnowQuality.class,
                                                                              "Opinion left on this snow.");
    /** The opinions left on the snows. */
    private static final Parameter<Configuration> SNOWS_KEY =
        SNOWS_TABLE.declare(SCHEMA, "snows", "The opinion left on a board on each snow, from 0 to 1.");

    /**
     * Create the opinions.
     */
    public GearOpinion
    {
        snows = Map.copyOf(snows);
    }

    /**
     * Read the opinions.
     * 
     * @param file The object.
     * @return The opinions.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    static GearOpinion read(Configuration file)
    {
        return new GearOpinion(MISSING_KEY.readDouble(file),
                               DRAG_KEY.readDouble(file),
                               SNOWS_TABLE.read(SNOWS_KEY.read(file)));
    }
}
