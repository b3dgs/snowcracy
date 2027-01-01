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
package com.b3dgs.snowcracy.nordic;

import java.util.List;

import com.b3dgs.snowcracy.operation.Status;

/**
 * The cross-country ski trails on a day: those open, and how many skiers they bring and take.
 */
public final class NordicDay
{
    /** The meters of a kilometer. */
    private static final double KILOMETER = 1000;

    /** What the trails follow. */
    private final NordicRules rules;
    /** The trails, in the order of the resort. */
    private final List<State> trails;
    /** The length of those open, in kilometers. */
    private final double kilometers;

    /**
     * Create the day.
     * 
     * @param rules What the trails follow.
     * @param trails The trails, in the order of the resort.
     */
    public NordicDay(NordicRules rules, List<State> trails)
    {
        super();
        this.rules = rules;
        this.trails = List.copyOf(trails);
        kilometers = trails.stream().filter(State::isOpen).mapToDouble(State::length).sum() / KILOMETER;
    }

    /**
     * Get a trail.
     * 
     * @param index Its index in the resort.
     * @return Its state.
     */
    public State getTrail(int index)
    {
        return trails.get(index);
    }

    /**
     * Get the length of the trails open.
     * 
     * @return The length, in kilometers, 0 if all are closed.
     */
    public double getKilometers()
    {
        return kilometers;
    }

    /**
     * Get how many skiers the trails open can take.
     * 
     * @return The skiers.
     */
    public int getRoom()
    {
        return (int) (kilometers * rules.room());
    }

    /**
     * Get how many skiers want to come.
     * 
     * @param people The people who would come for a day to a resort that has everything.
     * @return The skiers, at most those the trails can take.
     */
    public double getWishes(double people)
    {
        final double wishes = people * rules.share() * kilometers / (kilometers + rules.kilometers());
        return Math.min(getRoom(), wishes);
    }

    /**
     * A trail on a day.
     * 
     * @param status Whether it is open, or why not.
     * @param depth The snow on most of it, in centimeters.
     * @param length Its length, in meters.
     */
    public record State(Status status, double depth, double length)
    {
        /**
         * Tell whether it is open.
         * 
         * @return <code>true</code> if it is.
         */
        public boolean isOpen()
        {
            return status == Status.OPEN;
        }
    }
}
