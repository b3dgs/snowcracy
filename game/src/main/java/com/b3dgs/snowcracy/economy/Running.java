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
package com.b3dgs.snowcracy.economy;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.difficulty.Weight;

/**
 * What it costs to run the resort, in Flakes.
 * 
 * @param lift The staff of an open cable to another resort, a day.
 * @param power The part of its price that an open lift uses a day, for its motor.
 * @param run The machines that groom a kilometer of open run, a day, without their drivers.
 * @param water The price of a cubic meter of water.
 * @param energy The price of a kilowatt hour.
 * @param upkeep The part of its price that anything built needs a year.
 * @param office The offices of the resort, a day, all the year.
 */
public record Running(double lift,
                      double power,
                      double run,
                      double water,
                      double energy,
                      double upkeep,
                      double office)
{
    /** The members of the file. */
    static final Schema SCHEMA = new Schema();
    /** Staff of an open cable to another resort, a day. */
    private static final Parameter<Double> LIFT_KEY = SCHEMA.real("lift")
                                                            .description("Staff of a cable to another resort, a day.")
                                                            .min(0.0)
                                                            .required();
    /** Part of its price an open lift uses a day. */
    private static final Parameter<Double> POWER_KEY = SCHEMA.real("power")
                                                             .description("Part of its price an open lift uses a day.")
                                                             .min(0.0)
                                                             .max(1.0)
                                                             .required();
    /** Grooming of a kilometer of open run, a day. */
    private static final Parameter<Double> RUN_KEY = SCHEMA.real("run")
                                                           .description("Grooming of a kilometer of open run, a day.")
                                                           .min(0.0)
                                                           .required();
    /** Price of a cubic meter of water. */
    private static final Parameter<Double> WATER_KEY = SCHEMA.real("water")
                                                             .description("Price of a cubic meter of water.")
                                                             .min(0.0)
                                                             .required();
    /** Price of a kilowatt hour. */
    private static final Parameter<Double> ENERGY_KEY = SCHEMA.real("energy")
                                                              .description("Price of a kilowatt hour.")
                                                              .min(0.0)
                                                              .required();
    /** Part of its price a thing needs a year. */
    private static final Parameter<Double> UPKEEP_KEY = SCHEMA.real("upkeep")
                                                              .description("Part of its price a thing needs a year.")
                                                              .min(0.0)
                                                              .max(1.0)
                                                              .required();
    /** Offices of the resort, a day. */
    private static final Parameter<Double> OFFICE_KEY = SCHEMA.real("office")
                                                              .description("Offices of the resort, a day.")
                                                              .min(0.0)
                                                              .required();

    /**
     * Read the rules.
     * 
     * @param file The object.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    static Running read(Configuration file)
    {
        return new Running(LIFT_KEY.readDouble(file),
                           POWER_KEY.readDouble(file),
                           RUN_KEY.readDouble(file),
                           WATER_KEY.readDouble(file),
                           ENERGY_KEY.readDouble(file),
                           UPKEEP_KEY.readDouble(file),
                           OFFICE_KEY.readDouble(file));
    }

    /**
     * Get the costs of a difficulty.
     * 
     * @param difficulty How heavily each thing weighs.
     * @return The costs.
     */
    Running weigh(Difficulty difficulty)
    {
        final double factor = difficulty.getFactor(Weight.RUNNING);
        return new Running(lift * factor,
                           power * factor,
                           run * factor,
                           water * factor,
                           energy * factor,
                           upkeep * factor,
                           office * factor);
    }
}
