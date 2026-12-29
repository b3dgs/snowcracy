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

import java.util.EnumMap;
import java.util.Map;

import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * The visitors of a winter, counted when they go home.
 */
public final class Attendance
{
    /** The name in a saved game of: people. */
    private static final String PEOPLE_KEY = "people";
    /** The name in a saved game of: days. */
    private static final String DAYS_KEY = "days";
    /** The name in a saved game of: opinions. */
    private static final String OPINIONS_KEY = "opinions";
    /** The name in a saved game of: accidents. */
    private static final String ACCIDENTS_KEY = "accidents";
    /** The name of the complaints in a saved game. */
    private static final String REASONS_KEY = "reasons";
    /** The share of the people whose complaint is not told: they are too few. */
    private static final double FEW = 0.15;
    /** The people who came. */
    private int people;
    /** The days they skied, added. */
    private int days;
    /** The opinions of the people, added. */
    private double opinions;
    /** The accidents. */
    private int accidents;
    /** The people with each complaint. */
    private final Map<Reason, Integer> reasons = new EnumMap<>(Reason.class);

    /**
     * Create the count of a winter that starts.
     */
    Attendance()
    {
        super();
    }

    /**
     * Count a party that goes home.
     * 
     * @param party The party.
     */
    void add(Party party)
    {
        people += party.getSize();
        opinions += party.getSatisfaction() * party.getSize();
        reasons.merge(party.getReason(), Integer.valueOf(party.getSize()), Integer::sum);
    }

    /**
     * Count the people of a day.
     * 
     * @param present The people.
     */
    void addDay(int present)
    {
        days += present;
    }

    /**
     * Read figures from a saved game.
     * 
     * @param file What was written.
     * @return The figures.
     */
    static Attendance read(StateReader file)
    {
        final Attendance attendance = new Attendance();
        attendance.people = file.getInt(PEOPLE_KEY, 0);
        attendance.days = file.getInt(DAYS_KEY, 0);
        attendance.opinions = file.getDouble(OPINIONS_KEY, 0);
        attendance.accidents = file.getInt(ACCIDENTS_KEY, 0);
        final StateReader part = file.getPart(REASONS_KEY);
        for (final Reason reason : Reason.values())
        {
            if (part.has(reason.name()))
            {
                attendance.reasons.put(reason, Integer.valueOf(part.getInt(reason.name(), 0)));
            }
        }
        return attendance;
    }

    /**
     * Write the figures for a saved game.
     * 
     * @param file Where to write.
     */
    void write(StateWriter file)
    {
        file.put(PEOPLE_KEY, people);
        file.put(DAYS_KEY, days);
        file.put(OPINIONS_KEY, opinions);
        file.put(ACCIDENTS_KEY, accidents);
        file.putPart(REASONS_KEY,
                     part -> reasons.forEach((reason, count) -> part.put(reason.name(), count.longValue())));
    }

    /**
     * Count an accident.
     */
    void addAccident()
    {
        accidents++;
    }

    /**
     * Get the people who came.
     * 
     * @return The people.
     */
    public int getPeople()
    {
        return people;
    }

    /**
     * Get the days of all of them.
     * 
     * @return The days, added.
     */
    public int getDays()
    {
        return days;
    }

    /**
     * Get the accidents.
     * 
     * @return The accidents.
     */
    public int getAccidents()
    {
        return accidents;
    }

    /**
     * Get what they thought.
     * 
     * @return The mean opinion, from 0 to 1.
     */
    public double getSatisfaction()
    {
        return people == 0 ? 0 : opinions / people;
    }

    /**
     * Get what they complained about the most.
     * 
     * @return The reason, {@link Reason#NONE} when few people complained.
     */
    public Reason getReason()
    {
        return find(reasons);
    }

    /**
     * Find the most frequent complaint.
     * 
     * @param counts The people with each one.
     * @return The reason, {@link Reason#NONE} when few people complain.
     */
    static Reason find(Map<Reason, Integer> counts)
    {
        final int people = counts.values().stream().mapToInt(Integer::intValue).sum();
        Reason found = Reason.NONE;
        int most = (int) (people * FEW);
        for (final Map.Entry<Reason, Integer> entry : counts.entrySet())
        {
            if (entry.getKey() != Reason.NONE && entry.getValue().intValue() > most)
            {
                most = entry.getValue().intValue();
                found = entry.getKey();
            }
        }
        return found;
    }
}
