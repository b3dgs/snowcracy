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
import com.b3dgs.snowcracy.numeric.Maths;

/**
 * The prices of the lifts the player can choose.
 * 
 * @param step What a press of a button changes, in Flakes, and the lowest price.
 * @param highest The highest price, in Flakes.
 */
public record FareRules(double step, double highest)
{
    /** The members of the file. */
    static final Schema SCHEMA = new Schema();
    /** What a press of a button changes. */
    private static final Parameter<Double> STEP_KEY = SCHEMA.real("step")
                                                            .description("What a press changes, and the lowest price.")
                                                            .min(1.0)
                                                            .required();
    /** The highest price. */
    private static final Parameter<Double> HIGHEST_KEY = SCHEMA.real("highest")
                                                               .description("Highest price of a day of lifts.")
                                                               .min(1.0)
                                                               .required();

    /**
     * Read the rules.
     * 
     * @param file The object.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    static FareRules read(Configuration file)
    {
        return new FareRules(STEP_KEY.readDouble(file), HIGHEST_KEY.readDouble(file));
    }

    /**
     * Get the price after some presses of a button.
     * 
     * @param price The price, in Flakes.
     * @param steps The presses, negative to lower it.
     * @return The price, in Flakes.
     */
    int change(int price, int steps)
    {
        return (int) Math.round(Maths.clamp(price + steps * step, step, Math.max(step, highest)));
    }
}
