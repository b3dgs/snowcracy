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
package com.b3dgs.snowcracy.staff;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.FormatHeader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.difficulty.Weight;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.LiftType;

/**
 * How many people the resort needs in winter, how many can be hired and what they ask, read from a file. A pay is in
 * percent of the usual one.
 * 
 * @param chance The chance that a winter has few workers, from 0 to 1.
 * @param worst The part of the people wanted who come in the worst winter, at the usual pay.
 * @param best The part of the people wanted who come in the least bad of the winters with few workers.
 * @param plenty The part of the people wanted who would come in the best winter: over 1, some would for less.
 * @param response What the pay changes: 1.5 brings 15 % more people for a pay 10 % higher.
 * @param step What the pay is changed by.
 * @param lowest The lowest pay.
 * @param highest The highest pay.
 * @param automatic The highest pay the game offers by itself.
 * @param reach The kilometers of run a driver grooms in a night.
 * @param strain The part of the opinion of the visitors lost if everybody were missing: those who are there are tired.
 * @param crew What the people of the lifts ask.
 * @param drivers What the drivers of the groomers ask.
 * @param life How the people live their winter.
 * @param lifts The people each type of lift needs.
 */
public record StaffRules(double chance,
                         double worst,
                         double best,
                         double plenty,
                         double response,
                         int step,
                         int lowest,
                         int highest,
                         int automatic,
                         double reach,
                         double strain,
                         TradeRule crew,
                         TradeRule drivers,
                         LifeRules life,
                         Map<LiftType, Integer> lifts)
{
    /** The format of the file. */
    public static final String FORMAT = "game.staff";
    /** The members of the file. */
    public static final Schema SCHEMA = new Schema();
    /** The usual pay, in percent. */
    public static final int USUAL = 100;
    /** The kind and the version of the file. */
    private static final FormatHeader HEADER = SCHEMA.header(FORMAT, 1);
    /** The members of the lifts. */
    private static final Schema LIFTS_SCHEMA = new Schema();
    /** The people of each type of lift, under its name in lower case. */
    private static final Map<LiftType, Parameter<Integer>> LIFTS_KEYS = createLifts();
    /** The chance of few workers. */
    private static final Parameter<Double> CHANCE_KEY = SCHEMA.real("chance")
                                                              .description("Chance that a winter has few workers.")
                                                              .min(0.0)
                                                              .max(1.0)
                                                              .required();
    /** The people who come in the worst winter. */
    private static final Parameter<Double> WORST_KEY = SCHEMA.real("worst")
                                                             .description("Part of the people found at worst.")
                                                             .min(0.0)
                                                             .max(1.0)
                                                             .required();
    /** The people who come in the least bad of the bad winters. */
    private static final Parameter<Double> BEST_KEY = SCHEMA.real("best")
                                                            .description("Most of the people found with few workers.")
                                                            .min(0.0)
                                                            .max(1.0)
                                                            .required();
    /** The people who would come in the best winter. */
    private static final Parameter<Double> PLENTY_KEY = SCHEMA.real("plenty")
                                                              .description("Part of the people found at best.")
                                                              .min(1.0)
                                                              .required();
    /** What the pay changes. */
    private static final Parameter<Double> RESPONSE_KEY = SCHEMA.real("response")
                                                                .description("How much the pay changes who comes.")
                                                                .min(0.0)
                                                                .required();
    /** What the pay is changed by. */
    private static final Parameter<Integer> STEP_KEY = SCHEMA.integer("step")
                                                             .description("What the pay is changed by, in percent.")
                                                             .min(1)
                                                             .required();
    /** The lowest pay. */
    private static final Parameter<Integer> LOWEST_KEY = SCHEMA.integer("lowest")
                                                               .description("Lowest pay, in percent of the usual one.")
                                                               .min(1)
                                                               .max(USUAL)
                                                               .required();
    /** The highest pay. */
    private static final Parameter<Integer> HIGHEST_KEY = SCHEMA.integer("highest")
                                                                .description("Highest pay, in percent.")
                                                                .min(USUAL)
                                                                .required();
    /** The highest pay the game offers. */
    private static final Parameter<Integer> AUTOMATIC_KEY = SCHEMA.integer("automatic")
                                                                  .description("Highest pay the game offers itself.")
                                                                  .min(USUAL)
                                                                  .required();
    /** The kilometers a driver grooms. */
    private static final Parameter<Double> REACH_KEY = SCHEMA.real("reach")
                                                             .description("Kilometers a driver grooms in a night.")
                                                             .min(1.0)
                                                             .required();
    /** The opinion lost without staff. */
    private static final Parameter<Double> STRAIN_KEY = SCHEMA.real("strain")
                                                              .description("Opinion of a day lost without anybody.")
                                                              .min(0.0)
                                                              .max(1.0)
                                                              .required();
    /** The people of the lifts. */
    private static final Parameter<Configuration> CREW_KEY = SCHEMA.object("crew", TradeRule.SCHEMA)
                                                                   .description("What the people of the lifts ask.")
                                                                   .required();
    /** The drivers of the groomers. */
    private static final Parameter<Configuration> DRIVERS_KEY = SCHEMA.object("drivers", TradeRule.SCHEMA)
                                                                      .description("What the groomer drivers ask.")
                                                                      .required();
    /** How the people live. */
    private static final Parameter<Configuration> LIFE_KEY = SCHEMA.object("life", LifeRules.SCHEMA)
                                                                   .description("How the people live their winter.")
                                                                   .required();
    /** The people each type of lift needs. */
    private static final Parameter<Configuration> LIFTS_KEY = SCHEMA.object("lifts", LIFTS_SCHEMA)
                                                                    .description("People each type of lift needs.")
                                                                    .required();

    /**
     * Create the rules.
     */
    public StaffRules
    {
        lifts = Map.copyOf(lifts);
    }

    /**
     * Read the rules.
     * 
     * @param root The content of the file.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    public static StaffRules read(JsonValue root)
    {
        final Configuration file = new Configuration(root.asObject());
        HEADER.read(file);
        final Configuration members = LIFTS_KEY.read(file);
        final Map<LiftType, Integer> lifts = new EnumMap<>(LiftType.class);
        LIFTS_KEYS.forEach((type, people) -> lifts.put(type, people.read(members)));
        final StaffRules rules = new StaffRules(CHANCE_KEY.readDouble(file),
                                                WORST_KEY.readDouble(file),
                                                BEST_KEY.readDouble(file),
                                                PLENTY_KEY.readDouble(file),
                                                RESPONSE_KEY.readDouble(file),
                                                STEP_KEY.readInt(file),
                                                LOWEST_KEY.readInt(file),
                                                HIGHEST_KEY.readInt(file),
                                                AUTOMATIC_KEY.readInt(file),
                                                REACH_KEY.readDouble(file),
                                                STRAIN_KEY.readDouble(file),
                                                TradeRule.read(CREW_KEY.read(file)),
                                                TradeRule.read(DRIVERS_KEY.read(file)),
                                                LifeRules.read(LIFE_KEY.read(file)),
                                                lifts);
        if (rules.best < rules.worst)
        {
            throw file.createError(BEST_KEY.getName(), "Less than in the worst winter");
        }
        if (rules.automatic > rules.highest)
        {
            throw file.createError(AUTOMATIC_KEY.getName(), "More than the highest pay");
        }
        file.checkAllRead();
        return rules;
    }

    /**
     * Declare the people of each type of lift.
     * 
     * @return The members.
     */
    private static Map<LiftType, Parameter<Integer>> createLifts()
    {
        final Map<LiftType, Parameter<Integer>> members = new EnumMap<>(LiftType.class);
        for (final LiftType type : LiftType.values())
        {
            members.put(type,
                        LIFTS_SCHEMA.integer(type.name().toLowerCase(Locale.ENGLISH))
                                    .description("People it needs to run.")
                                    .min(1)
                                    .required());
        }
        return members;
    }

    /**
     * Get the rules of a difficulty.
     * 
     * @param difficulty How heavily each thing weighs.
     * @return The rules, with more or fewer winters without workers, and other wages.
     */
    public StaffRules weigh(Difficulty difficulty)
    {
        final double wages = difficulty.getFactor(Weight.RUNNING);
        return new StaffRules(Math.min(1, chance * difficulty.getFactor(Weight.HIRING)),
                              worst,
                              best,
                              plenty,
                              response,
                              step,
                              lowest,
                              highest,
                              automatic,
                              reach,
                              strain,
                              crew.weigh(wages),
                              drivers.weigh(wages),
                              life,
                              lifts);
    }

    /**
     * Get the people a lift needs to run.
     * 
     * @param type Its type.
     * @return The count.
     */
    public int getCrew(LiftType type)
    {
        return lifts.get(type).intValue();
    }

    /**
     * Get the rule of a trade.
     * 
     * @param trade The trade.
     * @return The rule.
     */
    TradeRule get(Trade trade)
    {
        return trade == Trade.CREW ? crew : drivers;
    }

    /**
     * Get the people who come.
     * 
     * @param trade What they do.
     * @param needed The people wanted.
     * @param known Those who already worked there and come back.
     * @param workers The part of them who come at the usual pay.
     * @param pay The pay, in percent.
     * @return The count, never more than wanted.
     */
    int getHired(Trade trade, int needed, int known, double workers, int pay)
    {
        final int near = Maths.clamp(Math.max(known, get(trade).locals()), 0, needed);
        return near + (int) Math.round((needed - near) * Math.min(1, getFound(workers, pay)));
    }

    /**
     * Get the pay the game offers.
     * 
     * @param workers The part of the people wanted who come at the usual pay.
     * @return The least pay that brings them all, in percent, from the usual one to the highest it offers by itself.
     */
    int getAutomaticPay(double workers)
    {
        int pay = USUAL;
        while (getFound(workers, pay) < 1 && pay + step <= automatic)
        {
            pay += step;
        }
        return pay;
    }

    /**
     * Get the part of the people wanted who come for a pay.
     * 
     * @param workers The part of them who come at the usual pay.
     * @param pay The pay, in percent.
     * @return The part, over 1 when there are more than wanted.
     */
    private double getFound(double workers, int pay)
    {
        return workers * Math.max(0, 1 + response * (pay - USUAL) / USUAL);
    }
}
