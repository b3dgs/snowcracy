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
package com.b3dgs.snowcracy.planning;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.resort.Station;

/**
 * Finds what is under the pointer: a station, a point of a run, a lift. The places on the picture are computed once.
 */
final class Picker
{
    /** How far from the pointer a thing is taken, in units of the marks of the map. */
    private static final double REACH = 13;
    /** How far from the pointer the station of the town is taken, as its houses are around it, in the same units. */
    private static final double TOWN_REACH = 45;

    /** The reach, in pixels. */
    private final double reach;
    /** The reach of the station of the town, in pixels. */
    private final double townReach;
    /** The stations. */
    private final Trace stations;
    /** The lifts, from the bottom to the top. */
    private final List<Trace> lifts = new ArrayList<>();
    /** The runs, from the top to the bottom. */
    private final List<Trace> runs = new ArrayList<>();

    /**
     * Create the picker.
     * 
     * @param view The view of the area.
     * @param resort The resort.
     */
    Picker(MapView view, Resort resort)
    {
        super();
        reach = REACH * view.getUnit();
        townReach = TOWN_REACH * view.getUnit();
        stations = new Trace(view, resort.stations().stream().map(Station::getPoint).toArray(GroundPoint[]::new));
        for (final Lift lift : resort.lifts())
        {
            lifts.add(new Trace(view, stations.points[lift.from()], stations.points[lift.to()]));
        }
        for (final Run run : resort.runs())
        {
            final Path path = run.path();
            final GroundPoint[] points = new GroundPoint[path.size()];
            for (int i = 0; i < points.length; i++)
            {
                points[i] = path.getPoint(i);
            }
            runs.add(new Trace(view, points));
        }
    }

    /**
     * Find a station.
     * 
     * @param x The column of the pointer, in pixels.
     * @param y The line of the pointer, in pixels.
     * @return Its place, <code>null</code> if there is none.
     */
    GroundPoint findStation(double x, double y)
    {
        final int index = stations.getNearest(x, y);
        final double limit = index == 0 ? townReach : reach;
        return stations.getDistance(index, x, y) <= limit ? stations.points[index] : null;
    }

    /**
     * Find a point of a run.
     * 
     * @param x The column of the pointer, in pixels.
     * @param y The line of the pointer, in pixels.
     * @return Its place, <code>null</code> if there is none.
     */
    GroundPoint findRunPoint(double x, double y)
    {
        GroundPoint found = null;
        double best = reach;
        for (final Trace run : runs)
        {
            final int index = run.getNearest(x, y);
            final double distance = run.getDistance(index, x, y);
            if (distance <= best && run.visible[index])
            {
                best = distance;
                found = run.points[index];
            }
        }
        return found;
    }

    /**
     * Find a lift or a run.
     * 
     * @param x The column of the pointer, in pixels.
     * @param y The line of the pointer, in pixels.
     * @return The nearest one, <code>null</code> if there is none.
     */
    Selection find(double x, double y)
    {
        Selection found = null;
        double best = reach;
        for (int i = 0; i < lifts.size(); i++)
        {
            final double distance = lifts.get(i).getLineDistance(x, y);
            if (distance <= best)
            {
                best = distance;
                found = new Selection(true, i);
            }
        }
        for (int i = 0; i < runs.size(); i++)
        {
            final double distance = runs.get(i).getLineDistance(x, y);
            if (distance <= best)
            {
                best = distance;
                found = new Selection(false, i);
            }
        }
        return found;
    }

    /**
     * Points with their places on the picture.
     */
    private static final class Trace
    {
        /** The points. */
        private final GroundPoint[] points;
        /** Their columns, in pixels. */
        private final double[] xs;
        /** Their lines, in pixels. */
        private final double[] ys;
        /** Whether nothing hides them. */
        private final boolean[] visible;

        /**
         * Create the trace.
         * 
         * @param view The view of the area.
         * @param points The points, one at least.
         */
        private Trace(MapView view, GroundPoint... points)
        {
            super();
            this.points = points;
            xs = new double[points.length];
            ys = new double[points.length];
            visible = new boolean[points.length];
            for (int i = 0; i < points.length; i++)
            {
                xs[i] = view.getX(points[i]);
                ys[i] = view.getY(points[i]);
                visible[i] = view.isVisible(points[i]);
            }
        }

        /**
         * Get the nearest point.
         * 
         * @param x The column, in pixels.
         * @param y The line, in pixels.
         * @return Its index.
         */
        private int getNearest(double x, double y)
        {
            int nearest = 0;
            for (int i = 1; i < points.length; i++)
            {
                if (getDistance(i, x, y) < getDistance(nearest, x, y))
                {
                    nearest = i;
                }
            }
            return nearest;
        }

        /**
         * Get the distance to a point.
         * 
         * @param index Its index.
         * @param x The column, in pixels.
         * @param y The line, in pixels.
         * @return The distance, in pixels.
         */
        private double getDistance(int index, double x, double y)
        {
            return Maths.length(xs[index] - x, ys[index] - y);
        }

        /**
         * Get the distance to the line through the points.
         * 
         * @param x The column, in pixels.
         * @param y The line, in pixels.
         * @return The distance, in pixels.
         */
        private double getLineDistance(double x, double y)
        {
            double best = Double.MAX_VALUE;
            for (int i = 1; i < points.length; i++)
            {
                final double dx = xs[i] - xs[i - 1];
                final double dy = ys[i] - ys[i - 1];
                final double square = Math.max(Double.MIN_NORMAL, dx * dx + dy * dy);
                final double share = Maths.clamp(((x - xs[i - 1]) * dx + (y - ys[i - 1]) * dy) / square, 0, 1);
                best = Math.min(best, Maths.length(xs[i - 1] + share * dx - x, ys[i - 1] + share * dy - y));
            }
            return best;
        }
    }
}
