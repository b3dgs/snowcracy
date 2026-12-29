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
import com.b3dgs.snowcracy.overlay.MapOverlay;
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
    private double thingReach;
    /** The reach of the station of the town, in pixels. */
    private double townReach;
    /** The view. */
    private final MapView view;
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
     * @param closeness How much closer than the whole map the player looks.
     */
    Picker(MapView view, Resort resort, double closeness)
    {
        super();
        this.view = view;
        setCloseness(closeness);
        stations = new Trace(view, resort.stations().stream().map(Station::getPoint).toArray(GroundPoint[]::new));
        for (final Lift lift : resort.lifts())
        {
            lifts.add(new Trace(view, stations.getPoint(lift.from()), stations.getPoint(lift.to())));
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
     * Find a lift or a run.
     * 
     * @param x The column of the pointer, in pixels.
     * @param y The line of the pointer, in pixels.
     * @return The nearest one, <code>null</code> if there is none.
     */
    Selection find(double x, double y)
    {
        Selection found = null;
        double best = thingReach;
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
}
