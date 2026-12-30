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
package com.b3dgs.snowcracy.link;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.resort.Station;

/**
 * Finds the shortest cable that can link two resorts, between two stations from which ski runs start.
 */
public final class LinkFinder
{
    // CHECKSTYLE OFF: MagicNumber (limits of a cable, each read once beside what it limits)

    /** The pairs of stations tried, the nearest ones first. */
    private static final int TRIES = 80;
    /** The points of a cable at which the ground is checked. */
    private static final int POINTS = 24;
    /** The most ground over the straight line between the stations, in meters: the masts carry the cable over it. */
    private static final double MASTS = 60;
    /** The longest gondola lift, in meters: a cable car then. */
    private static final double LONG = 3000;

    /** What is between the resorts. */
    private final Border border;

    /**
     * Create the finder.
     * 
     * @param border What is between the resorts.
     */
    public LinkFinder(Border border)
    {
        super();
        this.border = border;
    }

    /**
     * Find a cable.
     * 
     * @param first The first resort.
     * @param other The neighbor.
     * @return The cable, <code>null</code> if there is none.
     */
    public LinkPlan find(Resort first, Resort other)
    {
        final List<GroundPoint> starts = getStations(first);
        final List<Pair> pairs = new ArrayList<>();
        for (final GroundPoint end : getStations(other))
        {
            final GroundPoint far = border.toFirst(end);
            starts.forEach(start -> pairs.add(new Pair(start, far, end)));
        }
        pairs.sort(Comparator.comparingDouble(Pair::getLength));
        for (int i = 0; i < Math.min(TRIES, pairs.size()); i++)
        {
            final LinkPlan plan = create(pairs.get(i));
            if (plan != null)
            {
                return plan;
            }
        }
        return null;
    }

    /**
     * Get the stations from which ski runs start.
     * 
     * @param resort The resort.
     * @return Their places.
     */
    private static List<GroundPoint> getStations(Resort resort)
    {
        final SortedSet<Integer> starts = new TreeSet<>();
        for (final Run run : resort.runs())
        {
            if (run.start().isStation())
            {
                starts.add(Integer.valueOf(run.start().station()));
            }
        }
        final List<GroundPoint> points = new ArrayList<>();
        starts.forEach(index -> points.add(resort.stations().get(index.intValue()).getPoint()));
        return points;
    }

    /**
     * Create the cable between two stations.
     * 
     * @param pair The stations.
     * @return The cable, <code>null</code> if it cannot stand there.
     */
    private LinkPlan create(Pair pair)
    {
        final GroundPoint ridge = border.findRidge(pair.start, pair.far);
        final List<Station> line = new ArrayList<>();
        line.add(border.createStation(pair.start));
        if (ridge != null)
        {
            line.add(border.createStation(ridge));
        }
        line.add(border.createStation(pair.far));
        double longest = 0;
        double steepest = 0;
        for (int i = 1; i < line.size(); i++)
        {
            final Station from = line.get(i - 1);
            final Station to = line.get(i);
            if (!isClear(from, to))
            {
                return null;
            }
            final double distance = from.getPoint().getDistance(to.getPoint());
            longest = Math.max(longest, LinkPlan.getLength(from, to));
            steepest = Math.max(steepest, Math.abs(to.altitude() - from.altitude()) / Math.max(1, distance));
        }
        final LiftType type = longest > LONG || steepest > LiftType.GONDOLA.getFigures().maxSlope()
                                                                                                    ? LiftType.CABLE_CAR
                                                                                                    : LiftType.GONDOLA;
        final LiftType.Figures figures = type.getFigures();
        final boolean possible = longest <= figures.maxLength() && steepest <= figures.maxSlope();
        return possible ? new LinkPlan(line, pair.end, type) : null;
    }

    /**
     * Tell whether a cable goes over the ground.
     * 
     * @param from Its start.
     * @param to Its end.
     * @return <code>true</code> if it does.
     */
    private boolean isClear(Station from, Station to)
    {
        for (int i = 1; i < POINTS; i++)
        {
            final double share = i / (double) POINTS;
            final double cable = Maths.mix(from.altitude(), to.altitude(), share) + MASTS;
            if (border.getAltitude(from.getPoint().mix(to.getPoint(), share)) > cable)
            {
                return false;
            }
        }
        return true;
    }

    /**
     * Two stations.
     * 
     * @param start The one of the first resort.
     * @param far The one of the neighbor, on the ground of the first resort.
     * @param end The one of the neighbor, on its own ground.
     */
    private record Pair(GroundPoint start, GroundPoint far, GroundPoint end)
    {
        /**
         * Get how far they are.
         * 
         * @return The distance, in meters.
         */
        double getLength()
        {
            return start.getDistance(far);
        }
    }
}
