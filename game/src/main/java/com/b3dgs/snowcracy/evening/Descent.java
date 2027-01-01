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

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.visitors.Leg;

/**
 * The way the torches come down, along the open runs.
 * 
 * @param points The line from the top to the bottom.
 */
public record Descent(List<GroundPoint> points)
{
    /** The length from which no run is added above, in meters. */
    static final double LONGEST = 3000;
    /** The points for each one of the line of a run, as it is drawn. */
    private static final int BENDS = 4;
    /** The node of the town in the network of the runs. */
    private static final int TOWN = 0;

    /**
     * Create a way.
     */
    public Descent
    {
        points = List.copyOf(points);
    }

    /**
     * Find the longest way down to the town, without a black run when there is another one. Without any way to the
     * town, the torches come down to the nearest place a run leads to, so that the town sees them.
     * 
     * @param legs The lifts and the parts of runs that are open.
     * @param town Where the town is.
     * @return The way, <code>null</code> if no run is open. Ski routes are too dangerous in the dark.
     */
    static Descent find(List<Leg> legs, GroundPoint town)
    {
        final List<Leg> runs = new ArrayList<>();
        final List<Leg> easy = new ArrayList<>();
        for (final Leg leg : legs)
        {
            if (leg.isRun() && !leg.grade().isRoute())
            {
                runs.add(leg);
                if (leg.real() != Grade.BLACK && leg.grade() != Grade.BLACK)
                {
                    easy.add(leg);
                }
            }
        }
        List<Leg> way = climb(easy, TOWN, new ArrayDeque<>(), 0);
        if (way.isEmpty())
        {
            way = climb(runs, TOWN, new ArrayDeque<>(), 0);
        }
        if (way.isEmpty())
        {
            way = getNearest(easy.isEmpty() ? runs : easy, town);
        }
        return way.isEmpty() ? null : new Descent(trace(way));
    }

    /**
     * Find the longest way to a place.
     * 
     * @param runs The parts of runs.
     * @param node The place.
     * @param below The parts already followed, from the bottom.
     * @param length Their length, in meters.
     * @return The parts, from the bottom.
     */
    private static List<Leg> climb(List<Leg> runs, int node, Deque<Leg> below, double length)
    {
        List<Leg> best = new ArrayList<>(below);
        for (final Leg leg : runs)
        {
            if (length < LONGEST && leg.to() == node && !below.contains(leg))
            {
                below.addLast(leg);
                final List<Leg> way = climb(runs, leg.from(), below, length + leg.length());
                below.removeLast();
                best = getLength(way) > getLength(best) ? way : best;
            }
        }
        return best;
    }

    /**
     * Get the length of a way.
     * 
     * @param way The parts of runs.
     * @return The length, in meters, at most the longest one.
     */
    private static double getLength(List<Leg> way)
    {
        double length = 0;
        for (final Leg leg : way)
        {
            length += leg.length();
        }
        return Math.min(LONGEST, length);
    }

    /**
     * Find the longest way down to the place nearest to the town.
     * 
     * @param runs The parts of runs.
     * @param town Where the town is.
     * @return The parts, from the bottom, empty without any.
     */
    private static List<Leg> getNearest(List<Leg> runs, GroundPoint town)
    {
        Leg nearest = null;
        double least = Double.MAX_VALUE;
        for (final Leg leg : runs)
        {
            final double distance = leg.path().getPoint(leg.last()).getDistance(town);
            if (distance < least)
            {
                least = distance;
                nearest = leg;
            }
        }
        return nearest == null ? List.of() : climb(runs, nearest.to(), new ArrayDeque<>(), 0);
    }

    /**
     * Get the line of a way.
     * 
     * @param way The parts of runs, from the bottom.
     * @return The points, from the top.
     */
    private static List<GroundPoint> trace(List<Leg> way)
    {
        final List<GroundPoint> line = new ArrayList<>();
        for (final Leg leg : way)
        {
            final Path bent = leg.path().bend(BENDS);
            for (int i = leg.last() * BENDS; i >= leg.first() * BENDS; i--)
            {
                line.add(bent.getPoint(i));
            }
        }
        Collections.reverse(line);
        return line;
    }

    /**
     * Get the place the torches leave.
     * 
     * @return The place.
     */
    public GroundPoint getTop()
    {
        return points.get(0);
    }
}
