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
package com.b3dgs.snowcracy.resort;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.numeric.Pause;

/**
 * Finds the cross-country ski trails the player draws: the gentlest way through the points asked, back to the first
 * one.
 */
final class NordicSurveyor
{
    /** How far from a road or from the town a trail can start, in meters: its skiers come by car, not by lift. */
    private static final double REACH = 400;
    /** The shortest trail, in meters. */
    private static final double SHORTEST = 1000;
    /** How far from the cells the line may pass, in cells. */
    private static final double TOLERANCE = 0.8;

    /** The ground. */
    private final Survey survey;
    /** Finds the ways. */
    private final RouteFinder finder = new RouteFinder(Pause.NONE);
    /** The points of the last trail found, not to find again the parts that stay. */
    private List<GroundPoint> known = List.of();
    /** The cells of its parts. */
    private List<int[]> parts = List.of();
    /** The resort of these parts. */
    private Resort seen;

    /**
     * Create the surveyor.
     * 
     * @param survey The ground.
     */
    NordicSurveyor(Survey survey)
    {
        super();
        this.survey = survey;
    }

    /**
     * Find a trail.
     * 
     * @param points Where it starts, then the points it goes through, one at least.
     * @param closed Whether it then comes back where it starts.
     * @param resort The resort.
     * @return The trail.
     */
    NordicDraft find(List<GroundPoint> points, boolean closed, Resort resort)
    {
        final NordicRule rule = new NordicRule(survey, createUse(resort));
        // Another trail goes beside the others, not over them.
        resort.trails().forEach(trail -> rule.avoid(getCells(trail.path())));
        final List<GroundPoint> line = new ArrayList<>(points);
        if (closed)
        {
            line.add(points.get(0));
        }
        final boolean placed = !rule.isBlocked(points.get(points.size() - 1).toCell());
        final List<int[]> found = findParts(placed ? line : points.subList(0, points.size() - 1), rule, resort);
        Problem problem = Problem.NONE;
        if (!placed)
        {
            problem = Problem.GROUND;
        }
        else if (!isReached(points.get(0), resort))
        {
            problem = Problem.REACH;
        }
        else if (found.size() < line.size() - 1)
        {
            problem = Problem.NO_GENTLE;
        }
        return create(found, closed, problem);
    }

    /**
     * Find the parts of a trail, up to the first one without a way.
     * 
     * @param points The points.
     * @param rule What a way costs.
     * @param resort The resort.
     * @return The cells of each part.
     */
    private List<int[]> findParts(List<GroundPoint> points, NordicRule rule, Resort resort)
    {
        final List<int[]> found = new ArrayList<>();
        int same = 0;
        while (resort.equals(seen) && same < Math.min(points.size(), known.size())
               && points.get(same).equals(known.get(same)))
        {
            same++;
        }
        for (int i = 1; i < points.size(); i++)
        {
            final int from = points.get(i - 1).toCell();
            final int to = points.get(i).toCell();
            final int[] cells;
            if (i < same && i <= parts.size())
            {
                cells = parts.get(i - 1);
            }
            else
            {
                cells = from == to ? new int[]
                {
                    from
                } : finder.find(from, to, rule);
            }
            if (cells.length == 0)
            {
                break;
            }
            found.add(cells);
            rule.avoid(cells);
        }
        known = List.copyOf(points);
        parts = found;
        seen = resort;
        return found;
    }

    /**
     * Create the trail.
     * 
     * @param found The cells of its parts.
     * @param closed Whether it comes back where it starts.
     * @param problem Why it cannot go there.
     * @return The trail.
     */
    private NordicDraft create(List<int[]> found, boolean closed, Problem problem)
    {
        final int[] cells = found.stream()
                                 .flatMapToInt(part -> IntStream.of(part).limit(Math.max(1, part.length - 1L)))
                                 .toArray();
        if (found.isEmpty() || cells.length < 2)
        {
            return new NordicDraft(null, 0, 0, closed, closed && problem == Problem.NONE ? Problem.SHORT : problem);
        }
        final int[] last = found.get(found.size() - 1);
        final int[] way = IntStream.concat(IntStream.of(cells), IntStream.of(last[last.length - 1])).toArray();
        final List<Place> places = RoadLine.create(way, TOLERANCE);
        double length = 0;
        double climb = 0;
        for (int i = 1; i < places.size(); i++)
        {
            final double distance = places.get(i).getDistance(places.get(i - 1));
            final double rise = getAltitude(places.get(i)) - getAltitude(places.get(i - 1));
            length += Maths.length(distance, rise);
            climb += Math.max(0, rise);
        }
        final boolean small = closed && problem == Problem.NONE && length < SHORTEST;
        return new NordicDraft(new Path(places), length, climb, closed, small ? Problem.SHORT : problem);
    }

    /**
     * Get the altitude of a place.
     * 
     * @param place The place.
     * @return The altitude, in meters.
     */
    private double getAltitude(Place place)
    {
        return survey.getTerrain().getAltitude(place.u(), place.v());
    }

    /**
     * Check if skiers can come to a place without any lift.
     * 
     * @param start Where the trail starts.
     * @param resort The resort.
     * @return <code>true</code> if a road or the town is near.
     */
    private static boolean isReached(GroundPoint start, Resort resort)
    {
        return resort.stations().get(0).getPoint().getDistance(start) < REACH
               || Stream.concat(resort.town().roads().stream(), resort.town().streets().stream())
                        .anyMatch(road -> road.getPoint(road.getNearest(start)).getDistance(start) < REACH);
    }

    /**
     * Get the cells a line goes through.
     * 
     * @param path The line.
     * @return The cell of each point.
     */
    private static int[] getCells(Path path)
    {
        return IntStream.range(0, path.size()).map(i -> path.getPoint(i).toCell()).toArray();
    }

    /**
     * Mark where the ski runs are.
     * 
     * @param resort The resort.
     * @return The ski runs.
     */
    private static Network createUse(Resort resort)
    {
        final Network network = new Network(resort.stations().get(0).getPoint().toCell());
        for (final Run run : resort.runs())
        {
            for (int i = 0; i < run.path().size(); i++)
            {
                network.use(run.path().getPoint(i).toCell());
            }
        }
        return network;
    }
}
