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

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * The line of a run with its measures.
 * 
 * @param points Its points, about every 15 meters.
 * @param length Its length on the snow, in meters.
 * @param drop The height it goes down, in meters.
 * @param steepest The slope of its steepest 150 meters, in meters per meter.
 * @param climb The highest climb on its way, in meters.
 */
record RunLine(List<Place> points, double length, double drop, double steepest, double climb)
{
    // CHECKSTYLE OFF: MagicNumber (the measures of a groomed run, each read once beside what it measures)

    /** The distance between two points, in meters. */
    private static final double STEP = 15;
    /** The length over which the steepest slope is measured, in meters. */
    private static final double WINDOW = 150;
    /** The points on each side read to measure a turn. */
    private static final int TURN = 3;

    /**
     * Create a line along cells, rounded as a groomer would.
     * 
     * @param cells The cells.
     * @param from The first point.
     * @param to The last point.
     * @param strength How much it is rounded.
     * @param terrain The ground.
     * @return The line.
     */
    static RunLine create(int[] cells, Place from, Place to, int strength, Terrain terrain)
    {
        final double margin = 1.5 * Survey.CELL;
        final List<Place> places = new ArrayList<>();
        places.add(from);
        for (int i = 1; i < cells.length - 1; i++)
        {
            final Place place = Survey.getPlace(cells[i]);
            if (place.getDistance(from) > margin && place.getDistance(to) > margin)
            {
                places.add(place);
            }
        }
        places.add(to);
        return measure(round(divide(places, 20), strength), terrain);
    }

    /**
     * Cut a line in even steps.
     * 
     * @param places The points of the line.
     * @param step The length of a step, in meters.
     * @return The points of the steps, both ends included.
     */
    static List<Place> divide(List<Place> places, double step)
    {
        final List<Place> result = new ArrayList<>();
        for (int i = 0; i < places.size() - 1; i++)
        {
            final Place from = places.get(i);
            final Place to = places.get(i + 1);
            final int count = Math.max(1, (int) Math.round(from.getDistance(to) / step));
            for (int j = 0; j < count; j++)
            {
                result.add(from.mix(to, j / (double) count));
            }
        }
        result.add(places.get(places.size() - 1));
        return result;
    }

    /**
     * Round a line: each point is drawn between its neighbors, the ends stay.
     * 
     * @param places The points.
     * @param strength The number of passes.
     * @return The rounded line.
     */
    private static Place[] round(List<Place> places, int strength)
    {
        final Place[] line = places.toArray(new Place[0]);
        for (int pass = 0; pass < strength * 2; pass++)
        {
            for (int i = 1 + pass % 2; i < line.length - 1; i += 2)
            {
                final Place before = line[i - 1];
                final Place after = line[i + 1];
                line[i] = new Place(0.4 * line[i].u() + 0.3 * (before.u() + after.u()),
                                    0.4 * line[i].v() + 0.3 * (before.v() + after.v()));
            }
        }
        return line;
    }

    /**
     * Measure a line.
     * 
     * @param line The points of the line.
     * @param terrain The ground.
     * @return The line.
     */
    private static RunLine measure(Place[] line, Terrain terrain)
    {
        final List<Place> points = new ArrayList<>();
        points.add(line[0]);
        for (int i = 1; i < line.length; i++)
        {
            if (line[i].getDistance(points.get(points.size() - 1)) >= STEP || i == line.length - 1)
            {
                points.add(line[i]);
            }
        }
        return measure(points, terrain);
    }

    /**
     * Join lines, each one from the end of the one before. None of their points moves.
     * 
     * @param lines The lines, one at least.
     * @param terrain The ground.
     * @return The line.
     */
    static RunLine join(List<RunLine> lines, Terrain terrain)
    {
        final List<Place> points = new ArrayList<>(lines.get(0).points);
        for (int i = 1; i < lines.size(); i++)
        {
            final List<Place> next = lines.get(i).points;
            points.addAll(next.subList(1, next.size()));
        }
        return measure(points, terrain);
    }

    /**
     * Measure points.
     * 
     * @param points The points.
     * @param terrain The ground.
     * @return The line.
     */
    private static RunLine measure(List<Place> points, Terrain terrain)
    {
        final double[] altitudes = new double[points.size()];
        final double[] distances = new double[points.size()];
        altitudes[0] = terrain.getAltitude(points.get(0).u(), points.get(0).v());
        double length = 0;
        double lowest = altitudes[0];
        double climb = 0;
        for (int i = 1; i < altitudes.length; i++)
        {
            final Place point = points.get(i);
            final double distance = point.getDistance(points.get(i - 1));
            altitudes[i] = terrain.getAltitude(point.u(), point.v());
            distances[i] = distances[i - 1] + distance;
            length += Maths.length(distance, altitudes[i] - altitudes[i - 1]);
            climb = Math.max(climb, altitudes[i] - lowest);
            lowest = Math.min(lowest, altitudes[i]);
        }
        final double drop = altitudes[0] - altitudes[altitudes.length - 1];
        return new RunLine(points, length, drop, getSteepest(altitudes, distances), climb);
    }

    /**
     * Get the slope of the steepest part of a line.
     * 
     * @param altitudes The altitude of each point, in meters.
     * @param distances The distance of each point from the first one, in meters.
     * @return The slope, in meters per meter.
     */
    private static double getSteepest(double[] altitudes, double[] distances)
    {
        double steepest = 0;
        int first = 0;
        for (int i = 0; i < altitudes.length; i++)
        {
            while (distances[i] - distances[first] > WINDOW)
            {
                first++;
            }
            final double distance = distances[i] - distances[first];
            if (distance > 100)
            {
                steepest = Math.max(steepest, (altitudes[first] - altitudes[i]) / distance);
            }
        }
        return steepest;
    }

    /**
     * Get the measures of the run.
     * 
     * @return The measures.
     */
    RunProfile createProfile()
    {
        final double distance = new Path(points).getLength();
        return new RunProfile(length, drop, 100 * drop / Math.max(1, distance), 100 * steepest, climb);
    }

    /**
     * Get the point nearest to a place.
     * 
     * @param place The place.
     * @return The index of the point.
     */
    int getNearest(Place place)
    {
        int nearest = 0;
        for (int i = 1; i < points.size(); i++)
        {
            if (points.get(i).getDistance(place) < points.get(nearest).getDistance(place))
            {
                nearest = i;
            }
        }
        return nearest;
    }

    /**
     * Get how much it turns left and right.
     * 
     * @return The sum of its turns, in radians.
     */
    double getTurns()
    {
        double turns = 0;
        for (int i = TURN; i < points.size() - TURN; i++)
        {
            final Place point = points.get(i);
            final Place before = points.get(i - TURN);
            final Place after = points.get(i + TURN);
            turns += Maths.turn(Maths.angle(point.v() - before.v(), point.u() - before.u()),
                                Maths.angle(after.v() - point.v(), after.u() - point.u()))
                     / TURN;
        }
        return turns;
    }
}
