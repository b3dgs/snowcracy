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
package com.b3dgs.snowcracy.events;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;

/**
 * How one type of event goes.
 * 
 * @param weight How often it happens beside the others that are possible the same day.
 * @param delay The days between the answer and the start of what was accepted.
 * @param shortest The least days it lasts.
 * @param longest The most days it lasts.
 * @param acted The most days left once the player acted on what already happens.
 * @param price What it costs to act or to accept, in Flakes.
 * @param lift What it costs more for each lift, in Flakes.
 * @param usual What it changes when it goes well, or as long as the player does not act.
 * @param other What it changes when it goes wrong, or once the player acted.
 */
public record EventRule(double weight,
                        int delay,
                        int shortest,
                        int longest,
                        int acted,
                        double price,
                        double lift,
                        Effect usual,
                        Effect other)
{
    /** The members of the file. */
    static final Schema SCHEMA = new Schema();
    /** How often it happens. */
    private static final Parameter<Double> WEIGHT_KEY = SCHEMA.real("weight")
                                                              .description("How often it happens beside the others.")
                                                              .min(0.0)
                                                              .required();
    /** The days before it starts. */
    private static final Parameter<Integer> DELAY_KEY = SCHEMA.integer("delay")
                                                              .description("Days between the answer and the start.")
                                                              .min(0)
                                                              .defaultValue(0);
    /** The least days. */
    private static final Parameter<Integer> SHORTEST_KEY = SCHEMA.integer("shortest")
                                                                 .description("Least days it lasts.")
                                                                 .min(1)
                                                                 .required();
    /** The most days. */
    private static final Parameter<Integer> LONGEST_KEY = SCHEMA.integer("longest")
                                                                .description("Most days it lasts.")
                                                                .min(1)
                                                                .required();
    /** The days left once the player acted. */
    private static final Parameter<Integer> ACTED_KEY = SCHEMA.integer("acted")
                                                              .description("Most days left once the player acted.")
                                                              .min(0)
                                                              .defaultValue(0);
    /** The price. */
    private static final Parameter<Double> PRICE_KEY = SCHEMA.real("price")
                                                             .description("Cost to act or to accept.")
                                                             .min(0.0)
                                                             .defaultValue(0.0);
    /** The price for each lift. */
    private static final Parameter<Double> LIFT_KEY = SCHEMA.real("lift")
                                                            .description("Cost added for each lift.")
                                                            .min(0.0)
                                                            .defaultValue(0.0);
    /** The usual effect. */
    private static final Parameter<Configuration> USUAL_KEY = SCHEMA.object("usual", Effect.SCHEMA)
                                                                    .description("What it changes by itself.")
                                                                    .required();
    /** The other effect. */
    private static final Parameter<Configuration> OTHER_KEY = SCHEMA.object("other", Effect.SCHEMA)
                                                                    .description("Once acted, or when it goes wrong.")
                                                                    .required();

    /**
     * Read a rule.
     * 
     * @param file The object.
     * @return The rule.
     * @throws com.b3dgs.lionengine.DefinitionException If it is invalid.
     */
    static EventRule read(Configuration file)
    {
        final int shortest = SHORTEST_KEY.readInt(file);
        final int longest = LONGEST_KEY.readInt(file);
        if (longest < shortest)
        {
            throw file.createError(LONGEST_KEY.getName(), "Less than the least days");
        }
        return new EventRule(WEIGHT_KEY.readDouble(file),
                             DELAY_KEY.readInt(file),
                             shortest,
                             longest,
                             ACTED_KEY.readInt(file),
                             PRICE_KEY.readDouble(file),
                             LIFT_KEY.readDouble(file),
                             Effect.read(USUAL_KEY.read(file)),
                             Effect.read(OTHER_KEY.read(file)));
    }

    /**
     * Tell whether the player can do something about it.
     * 
     * @return <code>true</code> if acting costs something and changes something.
     */
    boolean isActed()
    {
        return acted > 0;
    }

    /**
     * Get the days it lasts.
     * 
     * @param share What was drawn, from 0 to 1.
     * @return The days.
     */
    int getLength(double share)
    {
        return Math.min(longest, shortest + (int) (share * (longest - shortest + 1)));
    }

    /**
     * Get what it costs to act or to accept.
     * 
     * @param lifts The lifts of the player.
     * @return The price, in Flakes, rounded to 1000.
     */
    long getPrice(int lifts)
    {
        final long thousand = 1000;
        return Math.round((price + lift * lifts) / thousand) * thousand;
    }

    /**
     * Make a trouble more or less serious.
     * 
     * @param factor What its days and its price are multiplied by.
     * @return The rule.
     */
    EventRule weigh(double factor)
    {
        return new EventRule(weight,
                             delay,
                             scale(shortest, factor),
                             scale(longest, factor),
                             acted,
                             price * factor,
                             lift * factor,
                             usual,
                             other);
    }

    /**
     * Multiply days.
     * 
     * @param days The days.
     * @param factor What they are multiplied by.
     * @return The days, 1 at least.
     */
    private static int scale(int days, double factor)
    {
        return Math.max(1, (int) Math.round(days * factor));
    }
}
