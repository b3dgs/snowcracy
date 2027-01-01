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
package com.b3dgs.snowcracy.evening;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.FormatHeader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.snowcracy.calendar.DayHours;
import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.difficulty.Weight;

/**
 * What the torchlight descent follows, read from a file.
 * 
 * @param weekday The day of the week, 0 for a Monday.
 * @param descent The whole hour the torches leave.
 * @param fireworks The hour of the fireworks.
 * @param end The hour of their end.
 * @param seconds How long the player sees it when the days fly by, in seconds.
 * @param gusts The gusts that cancel it, in kilometers per hour.
 * @param price What an evening costs, in Flakes.
 * @param pleasure The part of what the day lacked that it gives back to those who stay, from 0 to 1.
 */
public record EveningRules(int weekday, int descent, double fireworks, double end, double seconds, double gusts,
                           double price, double pleasure)
{
    /** The format of the file. */
    public static final String FORMAT = "game.evening";
    /** The members of the file. */
    public static final Schema SCHEMA = new Schema();
    /** The kind and the version of the file. */
    private static final FormatHeader HEADER = SCHEMA.header(FORMAT, 1);
    /** The day of the week. */
    private static final Parameter<Integer> WEEKDAY_KEY = SCHEMA.integer("weekday")
                                                                .description("Day of the week, 0 for a Monday.")
                                                                .min(0)
                                                                .max(GameDate.WEEK - 1)
                                                                .required();
    /** The start of the descent. */
    private static final Parameter<Integer> DESCENT_KEY = SCHEMA.integer("descent")
                                                                .description("Hour the torches leave.")
                                                                .min(DayHours.OPENING)
                                                                .max(DayHours.HOURS)
                                                                .required();
    /** The start of the fireworks. */
    private static final Parameter<Double> FIREWORKS_KEY = SCHEMA.real("fireworks")
                                                                 .description("Hour of the fireworks.")
                                                                 .min((double) DayHours.OPENING)
                                                                 .max((double) DayHours.HOURS)
                                                                 .required();
    /** The end of the fireworks. */
    private static final Parameter<Double> END_KEY = SCHEMA.real("end")
                                                           .description("Hour the fireworks end.")
                                                           .min((double) DayHours.OPENING)
                                                           .max((double) DayHours.HOURS)
                                                           .required();
    /** How long it is seen in the season. */
    private static final Parameter<Double> SECONDS_KEY = SCHEMA.real("seconds")
                                                               .description("Seconds it is seen for in the season.")
                                                               .min(1.0)
                                                               .required();
    /** The gusts that cancel it. */
    private static final Parameter<Double> GUSTS_KEY = SCHEMA.real("gusts")
                                                             .description("Gusts that cancel it, in km/h.")
                                                             .min(0.0)
                                                             .required();
    /** The price. */
    private static final Parameter<Double> PRICE_KEY = SCHEMA.real("price")
                                                             .description("Price of an evening, in Flakes.")
                                                             .min(0.0)
                                                             .required();
    /** The pleasure. */
    private static final Parameter<Double> PLEASURE_KEY = SCHEMA.real("pleasure")
                                                                .description("Part of what the day lacked given back.")
                                                                .min(0.0)
                                                                .max(1.0)
                                                                .required();

    /**
     * Read the rules.
     * 
     * @param root The file.
     * @return The rules.
     * @throws DefinitionException If it is invalid.
     */
    public static EveningRules read(JsonValue root)
    {
        final Configuration file = new Configuration(root.asObject());
        HEADER.read(file);
        final EveningRules rules = new EveningRules(WEEKDAY_KEY.readInt(file),
                                                    DESCENT_KEY.readInt(file),
                                                    FIREWORKS_KEY.readDouble(file),
                                                    END_KEY.readDouble(file),
                                                    SECONDS_KEY.readDouble(file),
                                                    GUSTS_KEY.readDouble(file),
                                                    PRICE_KEY.readDouble(file),
                                                    PLEASURE_KEY.readDouble(file));
        file.checkAllRead();
        if (rules.descent >= rules.fireworks || rules.fireworks >= rules.end)
        {
            throw new DefinitionException("The fireworks come after the descent, and end later",
                                          FORMAT,
                                          FIREWORKS_KEY.getName());
        }
        return rules;
    }

    /**
     * Get the rules of a difficulty.
     * 
     * @param difficulty How heavily each thing weighs.
     * @return The rules.
     */
    public EveningRules weigh(Difficulty difficulty)
    {
        return new EveningRules(weekday,
                                descent,
                                fireworks,
                                end,
                                seconds,
                                gusts,
                                price * difficulty.getFactor(Weight.RUNNING),
                                pleasure);
    }

    /**
     * Get the hour an act starts.
     * 
     * @param act The act.
     * @return The hour.
     */
    public double getStart(Act act)
    {
        return act == Act.DESCENT ? descent : fireworks;
    }

    /**
     * Get the act of an hour.
     * 
     * @param hour The hour since the midnight before.
     * @return The act, <code>null</code> before and after the evening.
     */
    Act getAct(double hour)
    {
        if (hour < descent || hour >= end)
        {
            return null;
        }
        return hour < fireworks ? Act.DESCENT : Act.FIREWORKS;
    }

    /**
     * Get how far an act is.
     * 
     * @param act The act.
     * @param hour The hour since the midnight before.
     * @return From 0 to 1, out of them before and after it.
     */
    double getShare(Act act, double hour)
    {
        final double start = getStart(act);
        return (hour - start) / ((act == Act.DESCENT ? fireworks : end) - start);
    }
}
