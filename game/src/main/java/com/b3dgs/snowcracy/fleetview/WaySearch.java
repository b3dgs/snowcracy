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
package com.b3dgs.snowcracy.fleetview;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The shortest ways from a place.
 */
final class WaySearch
{
    /** The place. */
    private final int start;
    /** How far each place seems, in meters. */
    private final double[] costs;
    /** The last way to each place, <code>null</code> without any. */
    private final Way[] last;

    /**
     * Find the ways.
     * 
     * @param start The place.
     * @param ways The ways from each place.
     */
    WaySearch(int start, List<List<Way>> ways)
    {
        super();
        this.start = start;
        costs = new double[ways.size()];
        last = new Way[ways.size()];
        Arrays.fill(costs, Double.POSITIVE_INFINITY);
        costs[start] = 0;
        final boolean[] known = new boolean[costs.length];
        int place = start;
        while (place >= 0)
        {
            known[place] = true;
            for (final Way way : ways.get(place))
            {
                final double cost = costs[place] + way.cost();
                if (cost < costs[way.to()])
                {
                    costs[way.to()] = cost;
                    last[way.to()] = way;
                }
            }
            place = getNearest(known);
        }
    }

    /**
     * Get the nearest place not known yet.
     * 
     * @param known Whether the way to each place is known.
     * @return The index of the place, -1 when no other one can be reached.
     */
    private int getNearest(boolean[] known)
    {
        int nearest = -1;
        for (int i = 0; i < costs.length; i++)
        {
            if (!known[i]
                && costs[i] < Double.POSITIVE_INFINITY
                && (nearest < 0 || costs[i] < costs[nearest]))
            {
                nearest = i;
            }
        }
        return nearest;
    }

    /**
     * Get the place the ways leave.
     * 
     * @return The index of the place.
     */
    int getStart()
    {
        return start;
    }

    /**
     * Get how far a place is.
     * 
     * @param place The index of the place.
     * @return The distance, infinite when no way goes there.
     */
    double getCost(int place)
    {
        return costs[place];
    }

    /**
     * Get the ways to a place.
     * 
     * @param end The index of the place.
     * @return The ways to follow, one after the other, none when no way goes there.
     */
    List<Way> getWays(int end)
    {
        final List<Way> ways = new ArrayList<>();
        for (Way way = last[end]; way != null; way = last[way.from()])
        {
            ways.add(way);
        }
        Collections.reverse(ways);
        return ways;
    }
}
