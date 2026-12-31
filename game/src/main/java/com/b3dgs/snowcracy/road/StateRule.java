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

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;

/**
 * What a state of the road does to the traffic.
 * 
 * @param flow The share of the cars of a clear road that can go up.
 * @param delay The time everybody loses, in minutes.
 */
public record StateRule(double flow, double delay)
{
    /** The members of the file. */
    static final Schema SCHEMA = new Schema();
    /** The least share of the cars. */
    private static final double LEAST = 0.05;
    /** The share of the cars. */
    private static final Parameter<Double> FLOW_KEY = SCHEMA.real("flow")
                                                            .description("Share of the cars that can go up.")
                                                            .min(LEAST)
                                                            .max(1.0)
                                                            .required();
    /** The time lost. */
    private static final Parameter<Double> DELAY_KEY = SCHEMA.real("delay")
                                                             .description("Time everybody loses, in min.")
                                                             .min(0.0)
                                                             .required();

    /**
     * Read the rule.
     * 
     * @param file The object.
     * @return The rule.
     * @throws com.b3dgs.lionengine.DefinitionException If it is invalid.
     */
    static StateRule read(Configuration file)
    {
        return new StateRule(FLOW_KEY.readDouble(file), DELAY_KEY.readDouble(file));
    }

    /**
     * Get the rule with another weight.
     * 
     * @param factor What its effect is multiplied by.
     * @return The rule.
     */
    StateRule weigh(double factor)
    {
        return new StateRule(Math.max(LEAST, 1 - (1 - flow) * factor), delay * factor);
    }
}
