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
import com.b3dgs.snowcracy.overlay.MapOverlay;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.resort.Station;

/**
 * Finds what is under the pointer: a station, a point of a run, a lift, a snow cannon. The places on the picture are
 * computed once.
 */
final class Picker
{
    /** How far from the pointer a thing is taken, in units of the marks of the map. */
    private static final double REACH = 13;
    /** How far from the pointer the station of the town is taken, as its houses are around it, in the same units. */
    private static final double TOWN_REACH = 45;

    /** The reach, in pixels. */
    private double thingReach;
    /** The reach of the station of the town, in pixels. */
    private double townReach;
    /** The view. */
    private final MapView view;
    /** The resort. */
    private final Resort resort;
    /** The stations. */
    private final Trace stations;
    /** The lifts, from the bottom to the top. */
    private final List<Trace> lifts = new ArrayList<>();
    /** The runs, from the top to the bottom. */
    private final List<Trace> runs = new ArrayList<>();
    /** The cross-country ski trails. */
    private final List<Trace> trails = new ArrayList<>();
    /** The blasting lines. */
    private final List<Trace> blasts = new ArrayList<>();
    /** The snow cannons, one by one. */
    private final List<Trace> cannons = new ArrayList<>();

    /**
     * Create the picker.
     * 
     * @param view The view of the area.
     * @param resort The resort.
     * @param closeness How much closer than the whole map the player looks.
     */
    Picker(MapView view, Resort resort, double closeness)
    {
        super();
        this.view = view;
        this.resort = resort;
        setCloseness(closeness);
        stations = new Trace(view, resort.stations().stream().map(Station::getPoint).toArray(GroundPoint[]::new));
        for (final Lift lift : resort.lifts())
        {
            lifts.add(new Trace(view, resort.getLine(lift).toArray(new GroundPoint[0])));
        }
        for (final Run run : resort.runs())
        {
            runs.add(trace(run.path()));
        }
        resort.trails().forEach(trail -> trails.add(trace(trail.path())));
        resort.blasts().forEach(line -> blasts.add(new Trace(view, line.getPylons().toArray(new GroundPoint[0]))));
        resort.cannons().forEach(line -> cannons.add(new Trace(view, line.getPlaces().toArray(new GroundPoint[0]))));
    }

    /**
     * Place a line on the picture.
     * 
     * @param path The line.
     * @return Its points.
     */
    private Trace trace(Path path)
    {
        final GroundPoint[] points = new GroundPoint[path.size()];
        for (int i = 0; i < points.length; i++)
        {
            points[i] = path.getPoint(i);
        }
        return new Trace(view, points);
    }

    /**
     * Take how close the player looks.
     * 
     * @param closeness How much closer than the whole map, 1 for the whole map.
     */
    void setCloseness(double closeness)
    {
        final double unit = view.getUnit() * MapOverlay.getGrowth(closeness) / closeness;
        thingReach = REACH * unit;
        townReach = TOWN_REACH * unit;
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
        final double limit = index == 0 ? townReach : thingReach;
        return stations.getDistance(index, x, y) <= limit ? stations.getPoint(index) : null;
    }

    /**
     * Tell whether the pointer is at a place.
     * 
     * @param point The place.
     * @param x The column of the pointer, in pixels.
     * @param y The line of the pointer, in pixels.
     * @return <code>true</code> if it is.
     */
    boolean isNear(GroundPoint point, double x, double y)
    {
        return Maths.length(view.getX(point) - x, view.getY(point) - y) <= thingReach;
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
        double best = thingReach;
        for (final Trace run : runs)
        {
            final int index = run.getNearest(x, y);
            final double distance = run.getDistance(index, x, y);
            if (distance <= best && run.isVisible(index))
            {
                best = distance;
                found = run.getPoint(index);
            }
        }
        return found;
    }

    /**
     * Find a visible place of a run.
     * 
     * @param x The column of the pointer, in pixels.
     * @param y The line of the pointer, in pixels.
     * @return The nearest one, <code>null</code> if there is none.
     */
    RunPlace findRunPlace(double x, double y)
    {
        RunPlace found = null;
        double best = thingReach;
        for (int i = 0; i < runs.size(); i++)
        {
            final Trace run = runs.get(i);
            final int index = run.getNearest(x, y);
            final double distance = run.getDistance(index, x, y);
            if (distance <= best && run.isVisible(index))
            {
                best = distance;
                found = new RunPlace(resort.runs().get(i).path(), index);
            }
        }
        return found;
    }

    /**
     * Find the place of a run the nearest to the pointer, however far.
     * 
     * @param path The line of the run.
     * @param x The column of the pointer, in pixels.
     * @param y The line of the pointer, in pixels.
     * @return The place, <code>null</code> if there is no such run any more.
     */
    RunPlace follow(Path path, double x, double y)
    {
        for (int i = 0; i < runs.size(); i++)
        {
            if (resort.runs().get(i).path() == path)
            {
                return new RunPlace(path, runs.get(i).getNearest(x, y));
            }
        }
        return null;
    }

    /**
     * Find a lift, a run or snow cannons.
     * 
     * @param x The column of the pointer, in pixels.
     * @param y The line of the pointer, in pixels.
     * @return The nearest one, <code>null</code> if there is none.
     */
    Selection find(double x, double y)
    {
        final Search search = new Search(x, y, thingReach);
        // What is as close is taken over what comes before.
        search.look(Selection.Kind.TRAIL, trails);
        search.look(Selection.Kind.BLAST, blasts);
        search.look(Selection.Kind.LIFT, lifts);
        search.look(Selection.Kind.RUN, runs);
        for (int i = 0; i < cannons.size(); i++)
        {
            final Trace line = cannons.get(i);
            search.keep(Selection.Kind.CANNONS, i, line.getDistance(line.getNearest(x, y), x, y));
        }
        return search.found;
    }

    /**
     * Keeps the closest thing to the pointer.
     */
    private static final class Search
    {
        /** The column of the pointer, in pixels. */
        private final double x;
        /** The line of the pointer, in pixels. */
        private final double y;
        /** The distance of the closest thing, in pixels. */
        private double best;
        /** The closest thing, <code>null</code> for none. */
        private Selection found;

        /**
         * Create the search.
         * 
         * @param x The column of the pointer, in pixels.
         * @param y The line of the pointer, in pixels.
         * @param reach How far a thing can be, in pixels.
         */
        private Search(double x, double y, double reach)
        {
            super();
            this.x = x;
            this.y = y;
            best = reach;
        }

        /**
         * Look at lines of a kind.
         * 
         * @param kind The kind.
         * @param lines The lines.
         */
        private void look(Selection.Kind kind, List<Trace> lines)
        {
            for (int i = 0; i < lines.size(); i++)
            {
                keep(kind, i, lines.get(i).getLineDistance(x, y));
            }
        }

        /**
         * Keep a thing if it is the closest one.
         * 
         * @param kind Its kind.
         * @param index Its index.
         * @param distance Its distance, in pixels.
         */
        private void keep(Selection.Kind kind, int index, double distance)
        {
            if (distance <= best)
            {
                best = distance;
                found = new Selection(kind, index);
            }
        }
    }
}
