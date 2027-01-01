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

import java.util.List;

import com.b3dgs.snowcracy.snowpark.ParkDay;

/**
 * How crowded each run, each lift and the snowpark are on a day, and what it changes to the accidents.
 */
public final class DayCrowding
{
    /** The levels. */
    private static final SkiLevel[] LEVELS = SkiLevel.values();

    /** How many skiers the runs suit. */
    private final CrowdingRules rules;
    /** Where the skiers go. */
    private final Traffic traffic;
    /** The snowpark. */
    private final ParkDay park;
    /** The queue from which a lift is too crowded, in seconds. */
    private final double patience;
    /** The skiers of each run, by hectare. */
    private final double[] densities;
    /** The most skiers by hectare each run suits. */
    private final double[] comforts;
    /** The skiers of each run against those it suits. */
    private final double[] loads;
    /** What the crowd multiplies the accidents of each level by. */
    private final double[] dangers = new double[LEVELS.length];

    /**
     * Count the skiers of a day.
     * 
     * @param rules What the visitors follow.
     * @param traffic Where the skiers go.
     * @param park The snowpark, with its riders.
     */
    DayCrowding(VisitorRules rules, Traffic traffic, ParkDay park)
    {
        super();
        this.rules = rules.crowding();
        this.traffic = traffic;
        this.park = park;
        patience = rules.opinion().patience() * Traffic.MINUTE;
        final List<Leg> legs = traffic.getTrails().getLegs();
        densities = new double[traffic.getTrails().getResort().runs().size()];
        comforts = new double[densities.length];
        loads = new double[densities.length];
        final double[] lengths = new double[densities.length];
        for (int i = 0; i < legs.size(); i++)
        {
            final Leg leg = legs.get(i);
            if (leg.isRun())
            {
                final double density = this.rules.getDensity(traffic.getSkiers(i));
                lengths[leg.index()] += leg.length();
                densities[leg.index()] += leg.length() * density;
                comforts[leg.index()] = this.rules.comfort().get(leg.real()).doubleValue();
            }
        }
        for (int i = 0; i < lengths.length; i++)
        {
            densities[i] /= Math.max(1, lengths[i]);
            loads[i] = densities[i] / Math.max(1, comforts[i]);
        }
        for (final SkiLevel level : LEVELS)
        {
            dangers[level.ordinal()] = measure(level, legs);
        }
    }

    /**
     * Get what the crowd multiplies the accidents of a level by, by where it skis.
     * 
     * @param level The level.
     * @param legs The legs of the trails.
     * @return 1 without a crowded run.
     */
    private double measure(SkiLevel level, List<Leg> legs)
    {
        double length = 0;
        double danger = 0;
        for (int i = 0; i < legs.size(); i++)
        {
            final Leg leg = legs.get(i);
            if (leg.isRun())
            {
                final double skied = traffic.getShare(level, i) * leg.length();
                length += skied;
                danger += skied * getRunDanger(leg.index());
            }
        }
        return length > 0 ? danger / length : 1;
    }

    /**
     * Get how close the skiers of a run are, the mean of its length.
     * 
     * @param run The index of the run.
     * @return The skiers by hectare.
     */
    public double getDensity(int run)
    {
        return densities[run];
    }

    /**
     * Get how close the skiers of a run can be without being too many.
     * 
     * @param run The index of the run.
     * @return The skiers by hectare, 0 for a run nobody can reach.
     */
    public double getComfort(int run)
    {
        return comforts[run];
    }

    /**
     * Get how crowded a run is.
     * 
     * @param run The index of the run.
     * @return The level.
     */
    public Crowding getRun(int run)
    {
        return Crowding.of(loads[run]);
    }

    /**
     * Get what the crowd multiplies the accidents of a run by.
     * 
     * @param run The index of the run.
     * @return 1 if it is not crowded.
     */
    public double getRunDanger(int run)
    {
        return rules.getDanger(loads[run]);
    }

    /**
     * Get how crowded a lift is: by its seats, then by its queue once they are all taken.
     * 
     * @param lift The index of the lift.
     * @return The level.
     */
    public Crowding getLift(int lift)
    {
        return traffic.getWait(lift) >= patience ? Crowding.CROWDED : Crowding.of(traffic.getUse(lift));
    }

    /**
     * Get how full a lift is.
     * 
     * @param lift The index of the lift.
     * @return The part of its seats that are taken, from 0 to 1.
     */
    public double getUse(int lift)
    {
        return traffic.getUse(lift);
    }

    /**
     * Tell whether the snowpark is open.
     * 
     * @return <code>true</code> if it can be ridden.
     */
    public boolean isParkOpen()
    {
        return !park.getOpen().isEmpty();
    }

    /**
     * Get how crowded the snowpark is.
     * 
     * @return The level.
     */
    public Crowding getPark()
    {
        return Crowding.of(getParkLoad());
    }

    /**
     * Get what the crowd multiplies the accidents of the snowpark by.
     * 
     * @return 1 if it is not crowded.
     */
    public double getParkDanger()
    {
        return rules.getDanger(getParkLoad());
    }

    /**
     * Get the riders against those the snowpark has room for.
     * 
     * @return 0 without riders, 1 when it is just full.
     */
    private double getParkLoad()
    {
        return (double) park.getRiders() / Math.max(1, park.getPlaces());
    }

    /**
     * Get what the crowd multiplies the accidents of a level by.
     * 
     * @param level The level.
     * @return 1 without a crowded run.
     */
    double getDanger(SkiLevel level)
    {
        return dangers[level.ordinal()];
    }
}
