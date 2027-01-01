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
package com.b3dgs.snowcracy.snowpark;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.Grade;

/**
 * The snowpark on a day: what is open in it, and how many ride there.
 */
public final class ParkDay
{
    /** A day without a park. */
    public static final ParkDay NONE = new ParkDay();

    /** What the park follows, <code>null</code> without a park. */
    private final ParkRules rules;
    /** Whether the park is open. */
    private final ParkStatus status;
    /** The snow on it, in centimeters. */
    private final double depth;
    /** What can be ridden. */
    private final List<Fixture> open = new ArrayList<>();
    /** Whether each feature shaped can be ridden. */
    private final Map<Fixture, ParkStatus> states;
    /** The people who want to ride. */
    private int riders;

    /**
     * Create a day without a park.
     */
    private ParkDay()
    {
        super();
        rules = null;
        status = ParkStatus.NONE;
        depth = 0;
        states = Map.of();
    }

    /**
     * Open what can be.
     * 
     * @param park The park.
     * @param running Whether its run is open.
     * @param depth The snow on it, in centimeters.
     * @param gusts The gusts of the wind there, in kilometers by hour.
     */
    public ParkDay(ParkEditor park, boolean running, double depth, double gusts)
    {
        super();
        rules = park.getRules();
        this.depth = depth;
        states = new HashMap<>();
        final ParkStatus whole = getStatus(park, running);
        for (final Fixture fixture : park.getPlan().fixtures())
        {
            final ParkStatus state = whole == ParkStatus.OPEN ? getStatus(park, fixture, gusts) : whole;
            states.put(fixture, state);
            if (state == ParkStatus.OPEN)
            {
                open.add(fixture);
            }
        }
        status = whole == ParkStatus.OPEN && open.isEmpty() ? getReason() : whole;
    }

    /**
     * Tell whether a park may open.
     * 
     * @param park The park.
     * @param running Whether its run is open.
     * @return Its status, whatever stands in it.
     */
    private static ParkStatus getStatus(ParkEditor park, boolean running)
    {
        final ParkStatus found;
        if (!park.isPlaced())
        {
            found = ParkStatus.NONE;
        }
        else if (park.getSite() == null)
        {
            found = ParkStatus.NO_RUN;
        }
        else if (!park.isShaped())
        {
            found = ParkStatus.PLANNED;
        }
        else
        {
            found = running ? ParkStatus.OPEN : ParkStatus.CLOSED;
        }
        return found;
    }

    /**
     * Tell whether a feature can be ridden while the park is open.
     * 
     * @param park The park.
     * @param fixture The feature.
     * @param gusts The gusts of the wind there, in kilometers by hour.
     * @return Its status.
     */
    private ParkStatus getStatus(ParkEditor park, Fixture fixture, double gusts)
    {
        final ParkStatus found;
        if (!park.isBuilt(fixture))
        {
            found = ParkStatus.PLANNED;
        }
        else if (depth < rules.get(fixture.feature()).snow())
        {
            found = ParkStatus.SNOW;
        }
        else
        {
            final boolean blown = fixture.feature().getKind().isSnow() && gusts > rules.gusts();
            found = blown ? ParkStatus.WIND : ParkStatus.OPEN;
        }
        return found;
    }

    /**
     * Get why nothing is open in a park that could be.
     * 
     * @return The most frequent reason, {@link ParkStatus#PLANNED} for an empty park.
     */
    private ParkStatus getReason()
    {
        final Map<ParkStatus, Integer> counts = new EnumMap<>(ParkStatus.class);
        states.values().forEach(state -> counts.merge(state, Integer.valueOf(1), Integer::sum));
        ParkStatus reason = ParkStatus.PLANNED;
        int most = 0;
        for (final Map.Entry<ParkStatus, Integer> count : counts.entrySet())
        {
            if (count.getValue().intValue() > most)
            {
                most = count.getValue().intValue();
                reason = count.getKey();
            }
        }
        return reason;
    }

    /**
     * Tell whether the park is open.
     * 
     * @return Its status.
     */
    public ParkStatus getStatus()
    {
        return status;
    }

    /**
     * Tell whether a feature can be ridden.
     * 
     * @param fixture The feature.
     * @return Its status.
     */
    public ParkStatus getStatus(Fixture fixture)
    {
        return states.getOrDefault(fixture, ParkStatus.PLANNED);
    }

    /**
     * Get the snow on the park.
     * 
     * @return The depth, in centimeters.
     */
    public double getDepth()
    {
        return depth;
    }

    /**
     * Get what can be ridden today.
     * 
     * @return The features.
     */
    public List<Fixture> getOpen()
    {
        return open;
    }

    /**
     * Get how much riders like the park, whoever else is there.
     * 
     * @param taste How much they like each level, from 0 to 1.
     * @return From 0 to 1.
     */
    public double getAppeal(ToDoubleFunction<Grade> taste)
    {
        final Map<Feature, Double> left = new EnumMap<>(Feature.class);
        double appeal = 0;
        for (final Fixture fixture : open)
        {
            final Feature feature = fixture.feature();
            final double share = left.getOrDefault(feature, Double.valueOf(1)).doubleValue();
            appeal += share * rules.get(feature).appeal() * taste.applyAsDouble(feature.getGrade());
            left.put(feature, Double.valueOf(share * rules.again()));
        }
        return appeal > 0 ? 1 - Maths.exp(-appeal / rules.enough()) : 0;
    }

    /**
     * Get the people the park can take today.
     * 
     * @return The people.
     */
    public int getPlaces()
    {
        int places = 0;
        for (final Fixture fixture : open)
        {
            places += rules.get(fixture.feature()).riders();
        }
        return places;
    }

    /**
     * Get what the shapers cost today.
     * 
     * @return The cost, in Flakes.
     */
    public long getCare()
    {
        double care = 0;
        for (final Fixture fixture : open)
        {
            care += rules.care() * rules.get(fixture.feature()).price();
        }
        return Math.round(care);
    }

    /**
     * Set the people who want to ride today.
     * 
     * @param people The people.
     */
    public void setRiders(int people)
    {
        if (this != NONE)
        {
            riders = open.isEmpty() ? 0 : people;
        }
    }

    /**
     * Get the people who ride today, even if some of them wait for long.
     * 
     * @return The people, 0 when it is closed.
     */
    public int getRiders()
    {
        return riders;
    }

    /**
     * Get the share of the riders the park has room for.
     * 
     * @return From 0 to 1, 1 without a rider.
     */
    public double getRoom()
    {
        return riders == 0 ? 1 : Math.min(1, (double) getPlaces() / riders);
    }
}
