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
import com.b3dgs.lionengine.FormatHeader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.difficulty.Weight;
import com.b3dgs.snowcracy.numeric.Maths;

/**
 * What the money of the resort follows, in Flakes.
 * 
 * @param empty The money at the start on an empty mountain.
 * @param developed The money at the start with a resort already built.
 * @param runMeter The price of a meter of run.
 * @param routeMeter The price of a meter of ski route, for its signs.
 * @param trailMeter The price of a meter of cross-country ski trail.
 * @param blastMeter The price of a meter of blasting line, its pylons included, in Flakes.
 * @param resort The price of a resort for another one, in shares of what it cost to build.
 * @param worth What a resort for sale is worth against the usual one, by its side.
 * @param concession The price of the right to build on a free mountain, in Flakes.
 * @param merger What a resort asks to merge instead.
 * @param income What the visitors pay.
 * @param rental What they pay for the equipment they rent.
 * @param lesson What they pay for the lessons of the ski school.
 * @param fare The prices of the lifts the player can choose.
 * @param loan What the bank lends.
 * @param repair What the repairs and the overhauls of the lifts cost.
 * @param running What it costs to run the resort.
 */
public record BudgetRules(double empty,
                          double developed,
                          double runMeter,
                          double routeMeter,
                          double trailMeter,
                          double blastMeter,
                          double resort,
                          WorthRules worth,
                          double concession,
                          MergerRules merger,
                          Income income,
                          RentalRules rental,
                          LessonRules lesson,
                          FareRules fare,
                          LoanRules loan,
                          RepairRules repair,
                          Running running)
{
    /** The format of the file. */
    public static final String FORMAT = "game.budget";
    /** The members of the file. */
    public static final Schema SCHEMA = new Schema();
    /** The kind and the version of the file. */
    private static final FormatHeader HEADER = SCHEMA.header(FORMAT, 1);
    /** Money at the start on an empty mountain. */
    private static final Parameter<Double> EMPTY_KEY = SCHEMA.real("empty")
                                                             .description("Money at the start on an empty mountain.")
                                                             .min(0.0)
                                                             .required();
    /** Money at the start with a resort built. */
    private static final Parameter<Double> DEVELOPED_KEY = SCHEMA.real("developed")
                                                                 .description("Money at the start with a resort built.")
                                                                 .min(0.0)
                                                                 .required();
    /** Price of a meter of run. */
    private static final Parameter<Double> RUN_KEY = SCHEMA.real("runMeter")
                                                           .description("Price of a meter of run.")
                                                           .min(0.0)
                                                           .required();
    /** Price of a meter of ski route. */
    private static final Parameter<Double> ROUTE_KEY = SCHEMA.real("routeMeter")
                                                             .description("Price of a meter of ski route.")
                                                             .min(0.0)
                                                             .required();
    /** Price of a meter of cross-country ski trail. */
    private static final Parameter<Double> TRAIL_KEY = SCHEMA.real("trailMeter")
                                                             .description("Price of a meter of cross-country trail.")
                                                             .min(0.0)
                                                             .required();
    /** The price of a meter of blasting line. */
    private static final Parameter<Double> BLAST_KEY = SCHEMA.real("blastMeter")
                                                             .description("Price of a meter of blasting line.")
                                                             .min(0.0)
                                                             .required();
    /** Price of a resort. */
    private static final Parameter<Double> RESORT_KEY = SCHEMA.real("resort")
                                                              .description("Price of a resort, in shares of its cost.")
                                                              .min(0.0)
                                                              .required();
    /** Worth of a resort. */
    private static final Parameter<Configuration> WORTH_KEY = SCHEMA.object("worth", WorthRules.SCHEMA)
                                                                    .description("What the side of a resort is worth.")
                                                                    .required();
    /** Price of a free mountain. */
    private static final Parameter<Double> CONCESSION_KEY = SCHEMA.real("concession")
                                                                  .description("Price to build on a free mountain.")
                                                                  .min(0.0)
                                                                  .required();
    /** What a merger asks. */
    private static final Parameter<Configuration> MERGER_KEY = SCHEMA.object("merger", MergerRules.SCHEMA)
                                                                     .description("What a resort asks to merge.")
                                                                     .required();
    /** What the visitors pay. */
    private static final Parameter<Configuration> INCOME_KEY = SCHEMA.object("income", Income.SCHEMA)
                                                                     .description("What the visitors pay.")
                                                                     .required();
    /** What the visitors pay for their equipment. */
    private static final Parameter<Configuration> RENTAL_KEY = SCHEMA.object("rental", RentalRules.SCHEMA)
                                                                     .description("What renting equipment costs.")
                                                                     .required();
    /** What the visitors pay for the lessons. */
    private static final Parameter<Configuration> LESSON_KEY = SCHEMA.object("lesson", LessonRules.SCHEMA)
                                                                     .description("What a day of lessons costs.")
                                                                     .required();
    /** The prices the player can choose. */
    private static final Parameter<Configuration> FARE_KEY = SCHEMA.object("fare", FareRules.SCHEMA)
                                                                   .description("Prices the player can choose.")
                                                                   .required();
    /** What the bank lends. */
    private static final Parameter<Configuration> LOAN_KEY = SCHEMA.object("loan", LoanRules.SCHEMA)
                                                                   .description("What the bank lends.")
                                                                   .required();
    /** What the repairs of the lifts cost. */
    private static final Parameter<Configuration> REPAIR_KEY = SCHEMA.object("repair", RepairRules.SCHEMA)
                                                                     .description("What repairing the lifts costs.")
                                                                     .required();
    /** What it costs to run the resort. */
    private static final Parameter<Configuration> RUNNING_KEY = SCHEMA.object("running", Running.SCHEMA)
                                                                      .description("What the resort costs to run.")
                                                                      .required();

    /**
     * Read the rules.
     * 
     * @param root The content of the file.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    public static BudgetRules read(JsonValue root)
    {
        final Configuration file = new Configuration(root.asObject());
        HEADER.read(file);
        final BudgetRules rules = new BudgetRules(EMPTY_KEY.readDouble(file),
                                                  DEVELOPED_KEY.readDouble(file),
                                                  RUN_KEY.readDouble(file),
                                                  ROUTE_KEY.readDouble(file),
                                                  TRAIL_KEY.readDouble(file),
                                              BLAST_KEY.readDouble(file),
                                                  RESORT_KEY.readDouble(file),
                                                  WorthRules.read(WORTH_KEY.read(file)),
                                                  CONCESSION_KEY.readDouble(file),
                                                  MergerRules.read(MERGER_KEY.read(file)),
                                                  Income.read(INCOME_KEY.read(file)),
                                                  RentalRules.read(RENTAL_KEY.read(file)),
                                                  LessonRules.read(LESSON_KEY.read(file)),
                                                  FareRules.read(FARE_KEY.read(file)),
                                                  LoanRules.read(LOAN_KEY.read(file)),
                                                  RepairRules.read(REPAIR_KEY.read(file)),
                                                  Running.read(RUNNING_KEY.read(file)));
        file.checkAllRead();
        return rules;
    }

    /**
     * Get the rules of a difficulty.
     * 
     * @param difficulty How heavily each thing weighs.
     * @return The rules, with more or less money at the start and other prices.
     */
    BudgetRules weigh(Difficulty difficulty)
    {
        final double cash = difficulty.getFactor(Weight.CASH);
        return new BudgetRules(empty * cash,
                               developed * cash,
                               runMeter * difficulty.getFactor(Weight.BUILDING),
                               routeMeter * difficulty.getFactor(Weight.BUILDING),
                               trailMeter * difficulty.getFactor(Weight.BUILDING),
                               blastMeter * difficulty.getFactor(Weight.BUILDING),
                               resort,
                               worth,
                               concession * difficulty.getFactor(Weight.BUILDING),
                               merger,
                               income,
                               rental,
                               lesson,
                               fare,
                               loan.weigh(difficulty),
                               repair.weigh(difficulty),
                               running.weigh(difficulty));
    }

    /**
     * Get the money at the start.
     * 
     * @param development How much of a whole resort is already built, from 0 to 1.
     * @return The money, in Flakes.
     */
    double getCash(double development)
    {
        return Maths.mix(empty, developed, development);
    }
}
