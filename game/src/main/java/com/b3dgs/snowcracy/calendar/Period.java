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

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;

/**
 * A part of each year, which may go over the end of the year.
 * 
 * @param first Its first day in the year, from 0.
 * @param last Its last day in the year, from 0, still in the period.
 */
public record Period(int first, int last)
{
    /** The members of a period in a file. */
    public static final Schema SCHEMA = new Schema();
    /** The first day. */
    private static final Parameter<String> FROM = SCHEMA.text("from")
                                                        .description("First day, month then day as in 12-25.")
                                                        .required();
    /** The last day. */
    private static final Parameter<String> TO = SCHEMA.text("to")
                                                      .description("Last day, month then day as in 12-25.")
                                                      .required();

    /**
     * Read a period.
     * 
     * @param file The object of the file.
     * @return The period.
     * @throws com.b3dgs.lionengine.DefinitionException If it is invalid.
     */
    public static Period read(Configuration file)
    {
        return new Period(readDay(file, FROM), readDay(file, TO));
    }

    /**
     * Read a day of the year.
     * 
     * @param file The object of the file.
     * @param member The member.
     * @return The day, from 0.
     * @throws com.b3dgs.lionengine.DefinitionException If there is no such day.
     */
    static int readDay(Configuration file, Parameter<String> member)
    {
        final int day = GameDate.parse(member.read(file));
        if (day < 0)
        {
            throw file.createError(member.getName(), "Not a day of the year, as in 12-25");
        }
        return day;
    }

    /**
     * Tell whether a day is in the period.
     * 
     * @param date The day.
     * @return <code>true</code> if it is.
     */
    public boolean contains(GameDate date)
    {
        final int day = date.getDayOfYear();
        return first <= last ? day >= first && day <= last : day >= first || day <= last;
    }

    /**
     * Tell whether a day is the first one of the period.
     * 
     * @param date The day.
     * @return <code>true</code> if it is.
     */
    public boolean isStart(GameDate date)
    {
        return date.getDayOfYear() == first;
    }

    /**
     * Tell whether a day is the one after the period.
     * 
     * @param date The day.
     * @return <code>true</code> if it is.
     */
    public boolean isOver(GameDate date)
    {
        return date.getDayOfYear() == (last + 1) % GameDate.YEAR;
    }

    /**
     * Get the length of the period.
     * 
     * @return The number of days, both ends included.
     */
    public int getLength()
    {
        return Math.floorMod(last - first, GameDate.YEAR) + 1;
    }
}
