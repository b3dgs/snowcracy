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
import java.util.Collections;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;

import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.resort.RunEnd;

/**
 * The ways of the snow groomers between the runs: along the runs, and along the lifts where no run goes.
 */
final class WayMap
{
    /** How much longer the way along a lift seems: a groomer rather follows the runs. */
    private static final double LIFT = 4;
    /** The parts to cut each part of a run in, so that its turns are round. */
    private static final int STEPS = 3;

    /** The resort. */
    private final Resort resort;
    /** The places where ways meet, the stations first. */
    private final List<GroundPoint> places = new ArrayList<>();
    /** The ways from each place. */
    private final List<List<Way>> ways = new ArrayList<>();
    /** The points of each run. */
    private final List<List<GroundPoint>> lines = new ArrayList<>();
    /** The place on each run at each of its points where a way leaves it. */
    private final List<NavigableMap<Integer, Integer>> stops = new ArrayList<>();
    /** The place at the top of each run. */
    private final int[] tops;
    /** The place at the bottom of each run. */
    private final int[] bottoms;

    /**
     * Find the ways of a resort.
     * 
     * @param resort The resort.
     */
    WayMap(Resort resort)
    {
        super();
        this.resort = resort;
        resort.stations().forEach(station -> add(station.getPoint()));
        final List<Run> runs = resort.runs();
        tops = new int[runs.size()];
        bottoms = new int[runs.size()];
        for (int i = 0; i < runs.size(); i++)
        {
            final List<GroundPoint> line = getPoints(runs.get(i).path().bend(STEPS));
            lines.add(line);
            stops.add(new TreeMap<>());
            tops[i] = place(runs.get(i).start(), line.get(0));
            bottoms[i] = place(runs.get(i).end(), line.get(line.size() - 1));
            stops.get(i).put(Integer.valueOf(0), Integer.valueOf(tops[i]));
            stops.get(i).put(Integer.valueOf(line.size() - 1), Integer.valueOf(bottoms[i]));
        }
        for (int i = 0; i < runs.size(); i++)
        {
            meet(runs.get(i).start(), tops[i]);
            meet(runs.get(i).end(), bottoms[i]);
        }
        for (int i = 0; i < runs.size(); i++)
        {
            cut(lines.get(i), stops.get(i));
        }
        for (final Lift lift : resort.lifts())
        {
            link(lift.from(), lift.to(), resort.getLine(lift), LIFT);
        }
    }

    /**
     * Get the points of a line.
     * 
     * @param path The line.
     * @return Its points.
     */
    private static List<GroundPoint> getPoints(Path path)
    {
        final List<GroundPoint> points = new ArrayList<>();
        for (int i = 0; i < path.size(); i++)
        {
            points.add(path.getPoint(i));
        }
        return points;
    }

    /**
     * Add a place.
     * 
     * @param point Where it is.
     * @return Its index.
     */
    private int add(GroundPoint point)
    {
        places.add(point);
        ways.add(new ArrayList<>());
        return places.size() - 1;
    }

    /**
     * Get the place at the end of a run.
     * 
     * @param end The end.
     * @param point Where it is.
     * @return Its index.
     */
    private int place(RunEnd end, GroundPoint point)
    {
        return end.isStation() ? end.station() : add(point);
    }

    /**
     * Let an end of a run meet the run it leaves or joins.
     * 
     * @param end The end.
     * @param place Its place.
     */
    private void meet(RunEnd end, int place)
    {
        if (!end.isRun())
        {
            return;
        }
        final List<GroundPoint> line = lines.get(end.run());
        final GroundPoint point = places.get(place);
        int nearest = 0;
        for (int i = 1; i < line.size(); i++)
        {
            if (line.get(i).getDistance(point) < line.get(nearest).getDistance(point))
            {
                nearest = i;
            }
        }
        final Integer other = stops.get(end.run()).putIfAbsent(Integer.valueOf(nearest), Integer.valueOf(place));
        if (other != null)
        {
            link(other.intValue(), place, List.of(places.get(other.intValue()), point), 1);
        }
    }

    /**
     * Add the ways along a run between its places.
     * 
     * @param line The points of the run.
     * @param met The place at each of its points where ways meet.
     */
    private void cut(List<GroundPoint> line, NavigableMap<Integer, Integer> met)
    {
        Integer before = met.firstKey();
        for (final Integer next : met.tailMap(before, false).keySet())
        {
            link(met.get(before).intValue(),
                 met.get(next).intValue(),
                 line.subList(before.intValue(), next.intValue() + 1),
                 1);
            before = next;
        }
    }

    /**
     * Add a way, to follow in both directions.
     * 
     * @param from A place.
     * @param to The other place.
     * @param points The points from a place to the other one.
     * @param weight How much longer it seems.
     */
    private void link(int from, int to, List<GroundPoint> points, double weight)
    {
        double length = 0;
        for (int i = 1; i < points.size(); i++)
        {
            length += points.get(i).getDistance(points.get(i - 1));
        }
        ways.get(from).add(new Way(from, to, length * weight, points));
        ways.get(to).add(new Way(to, from, length * weight, reverse(points)));
    }

    /**
     * Get points from the last to the first one.
     * 
     * @param points The points.
     * @return The points turned over.
     */
    private static List<GroundPoint> reverse(List<GroundPoint> points)
    {
        final List<GroundPoint> back = new ArrayList<>(points);
        Collections.reverse(back);
        return back;
    }

    /**
     * Plan the night of a groomer: from the town, always to the nearest run left, then back to the town.
     * 
     * @param view The view of the area.
     * @param runs The index of each run it grooms, one at least.
     * @return What it does, one after the other.
     */
    List<Leg> plan(MapView view, List<Integer> runs)
    {
        final List<Integer> left = new ArrayList<>(runs);
        final List<Leg> legs = new ArrayList<>();
        // The station of the town is the first one.
        final int home = places.isEmpty() ? tops[left.get(0).intValue()] : 0;
        int place = home;
        while (!left.isEmpty())
        {
            final WaySearch search = new WaySearch(place, ways);
            Integer next = left.get(0);
            for (final Integer run : left)
            {
                if (getCost(search, run.intValue()) < getCost(search, next.intValue()))
                {
                    next = run;
                }
            }
            left.remove(next);
            final int index = next.intValue();
            final boolean down = search.getCost(tops[index]) < search.getCost(bottoms[index]);
            follow(view, search, down ? tops[index] : bottoms[index], legs);
            legs.add(new Leg(view, down ? lines.get(index) : reverse(lines.get(index)), true));
            place = down ? bottoms[index] : tops[index];
        }
        follow(view, new WaySearch(place, ways), home, legs);
        return legs;
    }

    /**
     * Get the resort.
     * 
     * @return The resort.
     */
    Resort getResort()
    {
        return resort;
    }

    /**
     * Get how far a run is.
     * 
     * @param search The ways from where the groomer is.
     * @param run The index of the run.
     * @return The distance to its nearest end, infinite when no way goes there.
     */
    private double getCost(WaySearch search, int run)
    {
        return Math.min(search.getCost(tops[run]), search.getCost(bottoms[run]));
    }

    /**
     * Go to a place, straight when no way goes there.
     * 
     * @param view The view of the area.
     * @param search The ways from where the groomer is.
     * @param end The place.
     * @param legs Takes the way.
     */
    private void follow(MapView view, WaySearch search, int end, List<Leg> legs)
    {
        if (end != search.getStart())
        {
            final List<GroundPoint> points = new ArrayList<>();
            points.add(places.get(search.getStart()));
            search.getWays(end).forEach(way -> points.addAll(way.points()));
            points.add(places.get(end));
            legs.add(new Leg(view, points, false));
        }
    }
}
