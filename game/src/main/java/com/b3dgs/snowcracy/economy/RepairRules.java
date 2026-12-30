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
 * What the repairs and the overhauls of the lifts cost.
 * 
 * @param overhaul The part of the price of a lift its overhaul costs, from 0 to 1.
 * @param brief The part of the price of a lift a short repair costs, from 0 to 1.
 * @param serious The part of the price of a lift a long repair costs, from 0 to 1.
 * @param call What each repair costs besides, in Flakes.
 */
public record RepairRules(double overhaul, double brief, double serious, double call)
{
    /** The members of the file. */
    static final Schema SCHEMA = new Schema();
    /** The part of an overhaul. */
    private static final Parameter<Double> OVERHAUL_KEY = SCHEMA.real("overhaul")
                                                                .description("Part of its price a lift overhaul costs.")
                                                                .min(0.0)
                                                                .max(1.0)
                                                                .required();
    /** The part of a short repair. */
    private static final Parameter<Double> BRIEF_KEY = SCHEMA.real("brief")
                                                             .description("Part of its price a short repair costs.")
                                                             .min(0.0)
                                                             .max(1.0)
                                                             .required();
    /** The part of a long repair. */
    private static final Parameter<Double> SERIOUS_KEY = SCHEMA.real("serious")
                                                               .description("Part of its price a long repair costs.")
                                                               .min(0.0)
                                                               .max(1.0)
                                                               .required();
    /** What each repair costs besides. */
    private static final Parameter<Double> CALL_KEY = SCHEMA.real("call")
                                                            .description("What each repair costs besides.")
                                                            .min(0.0)
                                                            .required();

    /**
     * Read the rules.
     * 
     * @param file The object.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    static RepairRules read(Configuration file)
    {
        return new RepairRules(OVERHAUL_KEY.readDouble(file),
                               BRIEF_KEY.readDouble(file),
                               SERIOUS_KEY.readDouble(file),
                               CALL_KEY.readDouble(file));
    }

    /**
     * Get the rules of a difficulty.
     * 
     * @param difficulty How heavily each thing weighs.
     * @return The rules, with dearer or cheaper repairs.
     */
    RepairRules weigh(Difficulty difficulty)
    {
        final double factor = difficulty.getFactor(Weight.REPAIRS);
        return new RepairRules(overhaul * factor, brief * factor, serious * factor, call * factor);
    }
}
