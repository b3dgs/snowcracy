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

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;

/**
 * What makes the runs need the groomers, and the work it takes, read from a file. A need goes from 0 to 1.
 * 
 * @param start The need of a run that opens for the first time, from 0 to 1.
 * @param skiers The need the skiers of a day add to an open run.
 * @param snow The need each centimeter of new snow adds.
 * @param rain The need each millimeter of rain adds.
 * @param sun The need a whole day right under the sun adds.
 * @param heat The need each degree over 0 in the afternoon adds.
 * @param rough The need from which a run that is not groomed is bad to ski on.
 * @param least The work of the groomers on a smooth run, in shares of their usual one.
 * @param work The work a full need adds to it.
 * @param sheer The slope over which the work is slower, in percent, for the steepest part of a run.
 * @param slower The share of work such a run adds.
 */
public record GroomingRules(double start,
                            double skiers,
                            double snow,
                            double rain,
                            double sun,
                            double heat,
                            double rough,
                            double least,
                            double work,
                            double sheer,
                            double slower)
{
    /** The members of this part of the file. */
    static final Schema SCHEMA = new Schema();
    /** The need of a run that opens for the first time, from 0 to 1. */
    private static final Parameter<Double> START_KEY = SCHEMA.real("start")
                                                             .description("Need of a run that just opened.")
                                                             .min(0.0)
                                                             .max(1.0)
                                                             .required();
    /** The need the skiers of a day add to an open run. */
    private static final Parameter<Double> SKIERS_KEY = SCHEMA.real("skiers")
                                                              .description("Need the skiers of a day add.")
                                                              .min(0.0)
                                                              .max(1.0)
                                                              .required();
    /** The need each centimeter of new snow adds. */
    private static final Parameter<Double> SNOW_KEY = SCHEMA.real("snow")
                                                            .description("Need each cm of new snow adds.")
                                                            .min(0.0)
                                                            .required();
    /** The need each millimeter of rain adds. */
    private static final Parameter<Double> RAIN_KEY = SCHEMA.real("rain")
                                                            .description("Need each mm of rain adds.")
                                                            .min(0.0)
                                                            .required();
    /** The need a whole day right under the sun adds. */
    private static final Parameter<Double> SUN_KEY = SCHEMA.real("sun")
                                                           .description("Need a day right under the sun adds.")
                                                           .min(0.0)
                                                           .required();
    /** The need each degree over 0 in the afternoon adds. */
    private static final Parameter<Double> HEAT_KEY = SCHEMA.real("heat")
                                                            .description("Need each degree over 0 adds.")
                                                            .min(0.0)
                                                            .required();
    /** The need from which a run that is not groomed is bad to ski on. */
    private static final Parameter<Double> ROUGH_KEY = SCHEMA.real("rough")
                                                             .description("Need from which a run is rough.")
                                                             .min(0.0)
                                                             .max(1.0)
                                                             .required();
    /** The work of the groomers on a smooth run, in shares of their usual one. */
    private static final Parameter<Double> LEAST_KEY = SCHEMA.real("least")
                                                             .description("Work on a smooth run, 1 for the usual one.")
                                                             .min(0.0)
                                                             .required();
    /** The work a full need adds to it. */
    private static final Parameter<Double> WORK_KEY = SCHEMA.real("work")
                                                            .description("Work a full need adds.")
                                                            .min(0.0)
                                                            .required();
    /** The slope over which the work is slower. */
    private static final Parameter<Double> SHEER_KEY = SCHEMA.real("sheer")
                                                             .description("Slope from which it is slower, in percent.")
                                                             .min(0.0)
                                                             .required();
    /** The share of work such a run adds. */
    private static final Parameter<Double> SLOWER_KEY = SCHEMA.real("slower")
                                                              .description("Share of work a steep run adds.")
                                                              .min(0.0)
                                                              .required();

    /**
     * Read the rules.
     * 
     * @param file This part of the file.
     * @return The rules.
     */
    static GroomingRules read(Configuration file)
    {
        return new GroomingRules(START_KEY.readDouble(file),
                                 SKIERS_KEY.readDouble(file),
                                 SNOW_KEY.readDouble(file),
                                 RAIN_KEY.readDouble(file),
                                 SUN_KEY.readDouble(file),
                                 HEAT_KEY.readDouble(file),
                                 ROUGH_KEY.readDouble(file),
                                 LEAST_KEY.readDouble(file),
                                 WORK_KEY.readDouble(file),
                                 SHEER_KEY.readDouble(file),
                                 SLOWER_KEY.readDouble(file));
    }

    /**
     * Get the work of the groomers on a run.
     * 
     * @param need Its need, from 0 to 1.
     * @param slope The slope of its steepest part, in percent.
     * @return The work on each kilometer, 1 for the usual one.
     */
    double getWork(double need, double slope)
    {
        return (least + work * need) * (slope > sheer ? 1 + slower : 1);
    }
}
