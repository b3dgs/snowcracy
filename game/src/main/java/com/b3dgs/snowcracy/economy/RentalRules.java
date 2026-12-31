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

/**
 * What the visitors pay for the equipment they rent.
 * 
 * @param skis The price of a day of skis, in Flakes.
 * @param board The price of a day of snowboard, in Flakes.
 * @param most The largest part of what the lifts leave of a budget.
 * @param share The part the resort gets.
 */
public record RentalRules(double skis, double board, double most, double share)
{
    /** The members of the file. */
    static final Schema SCHEMA = new Schema();
    /** The price of skis. */
    private static final Parameter<Double> SKIS_KEY = SCHEMA.real("skis")
                                                            .description("Price of a day of skis.")
                                                            .min(0.0)
                                                            .required();
    /** The price of a snowboard. */
    private static final Parameter<Double> BOARD_KEY = SCHEMA.real("board")
                                                             .description("Price of a day of snowboard.")
                                                             .min(0.0)
                                                             .required();
    /** The largest part of a budget. */
    private static final Parameter<Double> MOST_KEY = SCHEMA.real("most")
                                                            .description("Largest part of what the lifts leave.")
                                                            .min(0.0)
                                                            .max(1.0)
                                                            .required();
    /** The part of the resort. */
    private static final Parameter<Double> SHARE_KEY = SCHEMA.real("share")
                                                             .description("Part of the price the resort gets.")
                                                             .min(0.0)
                                                             .max(1.0)
                                                             .required();

    /**
     * Read the rules.
     * 
     * @param file The object.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    static RentalRules read(Configuration file)
    {
        return new RentalRules(SKIS_KEY.readDouble(file),
                               BOARD_KEY.readDouble(file),
                               MOST_KEY.readDouble(file),
                               SHARE_KEY.readDouble(file));
    }

    /**
     * Get what a party pays for a day.
     * 
     * @param skiers The people on skis.
     * @param boarders The people on a snowboard.
     * @param left What the lifts leave of the budget of each one, in Flakes.
     * @return The price for all of them, in Flakes.
     */
    double getPaid(int skiers, int boarders, double left)
    {
        final double dearest = left * most;
        return skiers * Math.min(skis, dearest) + boarders * Math.min(board, dearest);
    }
}
