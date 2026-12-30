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
import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.difficulty.Weight;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.weather.Sky;

/**
 * How many people think of coming.
 * 
 * @param dayVisitors The people who may come for the day.
 * @param stayVisitors The people who may stay at the same time.
 * @param beds The beds of the town.
 * @param kilometers The runs that bring half of the people, in kilometers.
 * @param weekday The share of the day visitors on a working day.
 * @param saturday The share of the day visitors on a Saturday.
 * @param sunday The share of the day visitors on a Sunday.
 * @param holiday The share of the day visitors on a working day of the holidays.
 * @param lowSeason The share of the stays out of the holidays.
 * @param priceEffect What the price of the lifts does to who comes: 0 for nothing, 1 to halve it at a double price.
 * @param skies The share of the day visitors under each sky.
 */
public record Market(double dayVisitors,
                     double stayVisitors,
                     double beds,
                     double kilometers,
                     double weekday,
                     double saturday,
                     double sunday,
                     double holiday,
                     double lowSeason,
                     double priceEffect,
                     Map<Sky, Double> skies)
{
    /** The members of the file. */
    static final Schema SCHEMA = new Schema();
    /** The least of a divider. */
    private static final double LEAST = 0.1;
    /** The most a low price multiplies the people by. */
    private static final double RUSH = 1.5;
    /** The people who may come for the day. */
    private static final Parameter<Double> DAY_VISITORS_KEY = SCHEMA.real("dayVisitors")
                                                                    .description("People who may come for a day.")
                                                                    .min(0.0)
                                                                    .required();
    /** The people who may stay at the same time. */
    private static final Parameter<Double> STAY_VISITORS_KEY = SCHEMA.real("stayVisitors")
                                                                     .description("People who may stay at once.")
                                                                     .min(0.0)
                                                                     .required();
    /** The beds of the town. */
    private static final Parameter<Double> BEDS_KEY = SCHEMA.real("beds")
                                                            .description("Beds of the town.")
                                                            .min(0.0)
                                                            .required();
    /** The runs that bring half of the people, in kilometers. */
    private static final Parameter<Double> KILOMETERS_KEY = SCHEMA.real("kilometers")
                                                                  .description("Runs that bring half of them, in km.")
                                                                  .min(LEAST)
                                                                  .required();
    /** The share of the day visitors on a working day. */
    private static final Parameter<Double> WEEKDAY_KEY = SCHEMA.real("weekday")
                                                               .description("Share of them on a working day.")
                                                               .min(0.0)
                                                               .max(1.0)
                                                               .required();
    /** The share of the day visitors on a Saturday. */
    private static final Parameter<Double> SATURDAY_KEY = SCHEMA.real("saturday")
                                                                .description("Share of them on a Saturday.")
                                                                .min(0.0)
                                                                .max(1.0)
                                                                .required();
    /** The share of the day visitors on a Sunday. */
    private static final Parameter<Double> SUNDAY_KEY = SCHEMA.real("sunday")
                                                              .description("Share of them on a Sunday.")
                                                              .min(0.0)
                                                              .max(1.0)
                                                              .required();
    /** The share of the day visitors on a working day of holidays. */
    private static final Parameter<Double> HOLIDAY_KEY = SCHEMA.real("holiday")
                                                               .description("Share of them on a day of holidays.")
                                                               .min(0.0)
                                                               .max(1.0)
                                                               .required();
    /** The share of the stays out of the holidays. */
    private static final Parameter<Double> LOW_SEASON_KEY = SCHEMA.real("lowSeason")
                                                                  .description("Share of stays out of the holidays.")
                                                                  .min(0.0)
                                                                  .max(1.0)
                                                                  .required();
    /** How much the price of the lifts changes who comes. */
    private static final Parameter<Double> PRICE_EFFECT_KEY = SCHEMA.real("priceEffect")
                                                                    .description("Effect of the price on who comes.")
                                                                    .min(0.0)
                                                                    .required();
    /** The numbers of the member below. */
    private static final EnumTable<Sky> SKIES_TABLE = new EnumTable<>(Sky.class,
                                                                      "Share of the day visitors under this sky.");
    /** The share of the day visitors under each sky. */
    private static final Parameter<Configuration> SKIES_KEY =
        SKIES_TABLE.declare(SCHEMA, "skies", "The share of the day visitors under each sky.");

    /**
     * Create the rules.
     */
    public Market
    {
        skies = Map.copyOf(skies);
    }

    /**
     * Read the rules.
     * 
     * @param file The object.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    static Market read(Configuration file)
    {
        return new Market(DAY_VISITORS_KEY.readDouble(file),
                          STAY_VISITORS_KEY.readDouble(file),
                          BEDS_KEY.readDouble(file),
                          KILOMETERS_KEY.readDouble(file),
                          WEEKDAY_KEY.readDouble(file),
                          SATURDAY_KEY.readDouble(file),
                          SUNDAY_KEY.readDouble(file),
                          HOLIDAY_KEY.readDouble(file),
                          LOW_SEASON_KEY.readDouble(file),
                          PRICE_EFFECT_KEY.readDouble(file),
                          SKIES_TABLE.read(SKIES_KEY.read(file)));
    }

    /**
     * Get the people who may come for a day.
     * 
     * @param date The day.
     * @param holidays Whether it is in the school holidays.
     * @param sky Its sky.
     * @return The people.
     */
    double getDayVisitors(GameDate date, boolean holidays, Sky sky)
    {
        final double share = switch (date.getWeekday())
        {
            case GameDate.SATURDAY -> saturday;
            case GameDate.SUNDAY -> sunday;
            default -> holidays ? holiday : weekday;
        };
        return dayVisitors * share * skies.get(sky).doubleValue();
    }

    /**
     * Get what the price of the lifts does to the people who come.
     * 
     * @param price The price against the one that suits what is open, 1 for the same.
     * @return What the people are multiplied by, 1 for the same price.
     */
    double getAppeal(double price)
    {
        return Math.min(RUSH, Maths.pow(Math.max(LEAST, price), -priceEffect));
    }

    /**
     * Get the people who may stay at the same time.
     * 
     * @param holidays Whether it is in the school holidays.
     * @return The people.
     */
    double getStayVisitors(boolean holidays)
    {
        return holidays ? stayVisitors : stayVisitors * lowSeason;
    }

    /**
     * Get the market of a difficulty.
     * 
     * @param difficulty How heavily each thing weighs.
     * @return The market, with more or fewer people, beds for them, and more or less care for the price.
     */
    Market weigh(Difficulty difficulty)
    {
        final double factor = difficulty.getFactor(Weight.CROWDS);
        return new Market(dayVisitors * factor,
                          stayVisitors * factor,
                          beds * factor,
                          kilometers,
                          weekday,
                          saturday,
                          sunday,
                          holiday,
                          lowSeason,
                          priceEffect * difficulty.getFactor(Weight.PRICE),
                          skies);
    }
}
