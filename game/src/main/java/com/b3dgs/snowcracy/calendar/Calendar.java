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
package com.b3dgs.snowcracy.calendar;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.FormatHeader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;

/**
 * What happens each year at the same time, read from a file.
 * 
 * @param start The first day of the game.
 * @param winter When the lifts may run.
 * @param works When lifts and runs are built.
 * @param holidays The school holidays.
 * @param closing The hour the lifts close.
 * @param pace How fast the time runs.
 */
public record Calendar(GameDate start, Period winter, Period works, List<Holiday> holidays, double closing,
                       Pace pace)
{
    /** The format of the file. */
    public static final String FORMAT = "game.calendar";
    /** The members of the file. */
    public static final Schema SCHEMA = new Schema();
    /** The kind and the version of the file. */
    private static final FormatHeader HEADER = SCHEMA.header(FORMAT, 1);
    /** The first day of the game. */
    private static final Parameter<String> START_KEY = SCHEMA.text("start")
                                                             .description("First day of the game, as in 12-25.")
                                                             .required();
    /** When the lifts may run. */
    private static final Parameter<Configuration> WINTER_KEY = SCHEMA.object("winter", Period.SCHEMA)
                                                                     .description("When the lifts may run.")
                                                                     .required();
    /** When lifts and runs are built. */
    private static final Parameter<Configuration> WORKS_KEY = SCHEMA.object("works", Period.SCHEMA)
                                                                    .description("When lifts and runs are built.")
                                                                    .required();
    /** The school holidays. */
    private static final Parameter<List<Configuration>> HOLIDAYS_KEY = SCHEMA.object("holidays", Holiday.SCHEMA)
                                                                             .list()
                                                                             .description("The school holidays.")
                                                                             .required();
    /** The hour the lifts close. */
    private static final Parameter<Double> CLOSING_KEY = SCHEMA.real("closingHour")
                                                               .description("Hour the lifts close.")
                                                               .min(DayHours.OPENING + 1.0)
                                                               .max(DayHours.HOURS - 1.0)
                                                               .required();
    /** How fast the time runs. */
    private static final Parameter<Configuration> PACE_KEY = SCHEMA.object("pace", Pace.SCHEMA)
                                                                   .description("How fast the time runs.")
                                                                   .required();

    /**
     * Create a calendar.
     */
    public Calendar
    {
        holidays = List.copyOf(holidays);
    }

    /**
     * Read a calendar.
     * 
     * @param root The content of the file.
     * @return The calendar.
     * @throws com.b3dgs.lionengine.DefinitionException If it is invalid.
     */
    public static Calendar read(JsonValue root)
    {
        final Configuration file = new Configuration(root.asObject());
        HEADER.read(file);
        final Calendar calendar = new Calendar(new GameDate(Period.readDay(file, START_KEY)),
                                               Period.read(WINTER_KEY.read(file)),
                                               Period.read(WORKS_KEY.read(file)),
                                               readHolidays(file),
                                               CLOSING_KEY.readDouble(file),
                                               Pace.read(PACE_KEY.read(file)));
        file.checkAllRead();
        return calendar;
    }

    /**
     * Read the school holidays.
     * 
     * @param file The content of the file.
     * @return The holidays.
     */
    private static List<Holiday> readHolidays(Configuration file)
    {
        final List<Holiday> holidays = new ArrayList<>();
        for (final Configuration holiday : HOLIDAYS_KEY.read(file))
        {
            holidays.add(Holiday.read(holiday));
        }
        return holidays;
    }

    /**
     * Get the school holidays of a day.
     * 
     * @param date The day.
     * @return The holidays, <code>null</code> if there are none.
     */
    public Holiday getHoliday(GameDate date)
    {
        for (final Holiday holiday : holidays)
        {
            if (holiday.period().contains(date))
            {
                return holiday;
            }
        }
        return null;
    }

    /**
     * Check if the time went on since the first day.
     * 
     * @param days The days of the game since the first one, with what is passed of this one.
     * @return <code>true</code> if it did.
     */
    public boolean isStarted(double days)
    {
        return days > start.number();
    }
}
