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
import java.util.List;
import java.util.Map;

/**
 * The visitors of a day in a few numbers.
 */
public final class Summary
{
    /** The people of each level. */
    private final int[] levels = new int[SkiLevel.values().length];
    /** The people. */
    private int people;
    /** The people who came for the day only. */
    private int dayVisitors;
    /** The people who rent their equipment. */
    private int renting;
    /** The people on a snowboard. */
    private int boarders;
    /** The people who look for a lesson. */
    private int pupils;
    /** The budgets of the people, added, in Flakes. */
    private long budgets;
    /** The parties. */
    private final int parties;
    /** The opinions of the people, added. */
    private double opinions;
    /** The people with each complaint. */
    private final Map<Reason, Integer> reasons = new EnumMap<>(Reason.class);

    /**
     * Count the visitors.
     * 
     * @param present The parties in the resort.
     */
    Summary(List<Party> present)
    {
        super();
        parties = present.size();
        for (final Party party : present)
        {
            final int size = party.getSize();
            people += size;
            levels[party.getLevel().ordinal()] += size;
            dayVisitors += party.getDays() == 1 ? size : 0;
            renting += party.isRenting() ? size : 0;
            boarders += party.getBoarders();
            pupils += party.isLearning() ? party.getLessons().getPupils() : 0;
            budgets += (long) party.getBudget() * size;
            opinions += party.getSatisfaction() * size;
            reasons.merge(party.getReason(), Integer.valueOf(size), Integer::sum);
        }
    }

    /**
     * Get the people in the resort.
     * 
     * @return The people.
     */
    public int getPeople()
    {
        return people;
    }

    /**
     * Get the people who came for the day only.
     * 
     * @return The people.
     */
    public int getDayVisitors()
    {
        return dayVisitors;
    }

    /**
     * Get the people of a level.
     * 
     * @param level The level.
     * @return The people.
     */
    public int getPeople(SkiLevel level)
    {
        return levels[level.ordinal()];
    }

    /**
     * Get the people who rent their equipment.
     * 
     * @return The share, from 0 to 1.
     */
    public double getRenting()
    {
        return renting / getDivider();
    }

    /**
     * Get the people on a snowboard.
     * 
     * @return The share, from 0 to 1.
     */
    public double getBoarding()
    {
        return boarders / getDivider();
    }

    /**
     * Get the people who look for a lesson of the ski school today.
     * 
     * @return The people.
     */
    public int getPupils()
    {
        return pupils;
    }

    /**
     * Get what each one may spend.
     * 
     * @return The mean budget of a day, in Flakes.
     */
    public double getBudget()
    {
        return budgets / getDivider();
    }

    /**
     * Get how many come together.
     * 
     * @return The mean people of a party.
     */
    public double getSize()
    {
        return people / Math.max(1.0, parties);
    }

    /**
     * Get what they think of their stay.
     * 
     * @return The mean opinion, from 0 to 1.
     */
    public double getSatisfaction()
    {
        return opinions / getDivider();
    }

    /**
     * Get what they complain about the most.
     * 
     * @return The reason, {@link Reason#NONE} when few people complain.
     */
    public Reason getReason()
    {
        return Attendance.find(reasons);
    }

    /**
     * Get what the sums are divided by.
     * 
     * @return The people, 1 at least.
     */
    private double getDivider()
    {
        return Math.max(1, people);
    }
}
