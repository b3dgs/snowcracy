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
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.difficulty.Weight;

/**
 * Who the visitors are.
 * 
 * @param leastBudget The least each one may spend a day, in Flakes.
 * @param mostBudget The most each one may spend a day, in Flakes.
 * @param shares The share of the people of each level.
 * @param rentals The share of each level who rent their equipment.
 * @param boards The share of each level who are on a snowboard.
 * @param lessons The share of the parties of each level that take lessons, when they stay.
 * @param parents The share of the parents who learn with their children.
 */
public record People(double leastBudget,
                     double mostBudget,
                     Map<SkiLevel, Double> shares,
                     Map<SkiLevel, Double> rentals,
                     Map<SkiLevel, Double> boards,
                     Map<SkiLevel, Double> lessons,
                     double parents)
{
    /** The members of the file. */
    static final Schema SCHEMA = new Schema();
    /** The least each one may spend a day, in Flakes. */
    private static final Parameter<Double> LEAST_BUDGET_KEY = SCHEMA.real("leastBudget")
                                                                    .description("Least each spends a day, in Flakes.")
                                                                    .min(0.0)
                                                                    .required();
    /** The most each one may spend a day, in Flakes. */
    private static final Parameter<Double> MOST_BUDGET_KEY = SCHEMA.real("mostBudget")
                                                                   .description("Most each spends a day, in Flakes.")
                                                                   .min(0.0)
                                                                   .required();
    /** The numbers of the member below. */
    private static final EnumTable<SkiLevel> SHARES_TABLE = new EnumTable<>(SkiLevel.class,
                                                                            "Share of the people of this level.");
    /** The share of the people of each level. */
    private static final Parameter<Configuration> SHARES_KEY =
        SHARES_TABLE.declare(SCHEMA, "shares", "The share of the people of each level.");
    /** The numbers of the member below. */
    private static final EnumTable<SkiLevel> RENTALS_TABLE = new EnumTable<>(SkiLevel.class,
                                                                             "Share of this level who rent.");
    /** The share of each level who rent their equipment. */
    private static final Parameter<Configuration> RENTALS_KEY =
        RENTALS_TABLE.declare(SCHEMA, "rentals", "The share of each level who rent their equipment.");
    /** The shares on a snowboard. */
    private static final EnumTable<SkiLevel> BOARDS_TABLE = new EnumTable<>(SkiLevel.class,
                                                                            "Share of this level on a snowboard.");
    /** The shares on a snowboard. */
    private static final Parameter<Configuration> BOARDS_KEY =
        BOARDS_TABLE.declare(SCHEMA, "boards", "The share of each level who are on a snowboard.");
    /** The shares who take lessons. */
    private static final EnumTable<SkiLevel> LESSONS_TABLE = new EnumTable<>(SkiLevel.class,
                                                                             "Share of this level who take lessons.");
    /** The shares who take lessons. */
    private static final Parameter<Configuration> LESSONS_KEY =
        LESSONS_TABLE.declare(SCHEMA, "lessons", "The share of each level who take lessons.");
    /** The parents who learn. */
    private static final Parameter<Double> PARENTS_KEY = SCHEMA.real("parents")
                                                               .description("Share of parents who learn too.")
                                                               .min(0.0)
                                                               .max(1.0)
                                                               .required();

    /**
     * Create the rules.
     */
    public People
    {
        shares = Map.copyOf(shares);
        rentals = Map.copyOf(rentals);
        boards = Map.copyOf(boards);
        lessons = Map.copyOf(lessons);
    }

    /**
     * Read the rules.
     * 
     * @param file The object.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    static People read(Configuration file)
    {
        return new People(LEAST_BUDGET_KEY.readDouble(file),
                          MOST_BUDGET_KEY.readDouble(file),
                          SHARES_TABLE.read(SHARES_KEY.read(file)),
                          RENTALS_TABLE.read(RENTALS_KEY.read(file)),
                          BOARDS_TABLE.read(BOARDS_KEY.read(file)),
                          LESSONS_TABLE.read(LESSONS_KEY.read(file)),
                          PARENTS_KEY.readDouble(file));
    }

    /**
     * Get the people of a difficulty.
     * 
     * @param difficulty How heavily each thing weighs.
     * @return The people, with larger or smaller budgets.
     */
    People weigh(Difficulty difficulty)
    {
        final double factor = difficulty.getFactor(Weight.SPENDING);
        return new People(leastBudget * factor, mostBudget * factor, shares, rentals, boards, lessons, parents);
    }
}
