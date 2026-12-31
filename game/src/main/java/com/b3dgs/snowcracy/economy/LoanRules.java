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
 * What the bank lends, and what it asks for it. Each value only weighs on the loans, so a difficulty can scale it.
 * 
 * @param step What is borrowed or paid back at once, in Flakes.
 * @param least What the bank lends to a resort with nothing built, in Flakes.
 * @param share The part of the price of what is built that it lends in addition, from 0 to 1.
 * @param interest The part of what is left to pay that it asks each year, from 0 to 1.
 * @param years The years to pay a loan back.
 * @param patience The least days the bank waits for a resort in debt, then until the end of the winter.
 */
public record LoanRules(double step, double least, double share, double interest, double years, double patience)
{
    /** The members of the file. */
    static final Schema SCHEMA = new Schema();
    /** What is borrowed or paid back at once. */
    private static final Parameter<Double> STEP_KEY = SCHEMA.real("step")
                                                            .description("What is borrowed or paid back at once.")
                                                            .min(1.0)
                                                            .required();
    /** What the bank lends with nothing built. */
    private static final Parameter<Double> LEAST_KEY = SCHEMA.real("least")
                                                             .description("What the bank lends with nothing built.")
                                                             .min(0.0)
                                                             .required();
    /** Part of the price of what is built it lends as well. */
    private static final Parameter<Double> SHARE_KEY = SCHEMA.real("share")
                                                             .description("Part of what is built it lends as well.")
                                                             .min(0.0)
                                                             .max(1.0)
                                                             .required();
    /** Interest of a year. */
    private static final Parameter<Double> INTEREST_KEY = SCHEMA.real("interest")
                                                                .description("Interest of a year, 0.05 for 5 %.")
                                                                .min(0.0)
                                                                .max(1.0)
                                                                .required();
    /** Years to pay a loan back. */
    private static final Parameter<Double> YEARS_KEY = SCHEMA.real("years")
                                                             .description("Years to pay a loan back.")
                                                             .min(1.0)
                                                             .required();
    /** Least days the bank waits for a resort in debt. */
    private static final Parameter<Double> PATIENCE_KEY = SCHEMA.real("patience")
                                                                .description("Least days the bank waits in debt.")
                                                                .min(1.0)
                                                                .required();

    /**
     * Read the rules.
     * 
     * @param file The object.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    static LoanRules read(Configuration file)
    {
        return new LoanRules(STEP_KEY.readDouble(file),
                             LEAST_KEY.readDouble(file),
                             SHARE_KEY.readDouble(file),
                             INTEREST_KEY.readDouble(file),
                             YEARS_KEY.readDouble(file),
                             PATIENCE_KEY.readDouble(file));
    }

    /**
     * Get the rules of a difficulty.
     * 
     * @param difficulty How heavily each thing weighs.
     * @return The rules, with a higher or a lower interest, and a more or less patient bank.
     */
    LoanRules weigh(Difficulty difficulty)
    {
        return new LoanRules(step,
                             least,
                             share,
                             interest * difficulty.getFactor(Weight.INTEREST),
                             years,
                             patience * difficulty.getFactor(Weight.PATIENCE));
    }
}
