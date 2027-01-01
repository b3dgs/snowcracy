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

package com.b3dgs.snowcracy.avalancheview;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.NordicTrail;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.resort.Station;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Finds the ways the avalanches can take: down the steep slopes over the forest that the player sees.
 */
final class SlideFinder
{
    /** The shortest way, in meters. */
    static final double SHORTEST = 450;
    /** The longest way, in meters. */
    static final double LONGEST = 1700;
    /** The places where the snow can break on a side of the area. */
    private static final int PLACES = 72;
    /** The ground without places at the edges of the area, in sides of the area. */
    private static final double EDGE = 0.03;
    /** The slope where the snow breaks, in percent: 30 degrees. */
    private static final double STEEP = 58;
    /** The steepest slope that keeps enough snow, in percent: bare rock is steeper. */
    private static final double SHEER = 88;
    /** The slope where the snow stops, in percent. */
    private static final double FLAT = 20;
    /** The distance between two places where the snow breaks, in meters. */
    private static final double APART = 260;
    /** How far under the edge of the forest an avalanche goes, in shares of the height of the mountain. */
    private static final double CLEARED = 0.03;
    /** How much of its direction the snow keeps at each step. */
    private static final double KEPT = 0.55;
    /** The distance between two heights read to find the way down, in sides of the area. */
    private static final double REACH = 0.003;
    /** How far from a lift, a run or a trail an avalanche passes, in meters. */
    private static final double SAFE = 190;
    /** The shortest way of the snow a charge sets off, in meters. */
    private static final double BLASTED = 100;
    /** How far from a run or a trail this snow stops, in meters. */
    private static final double CLOSE = 60;

    /** The view of the area. */
    private final MapView view;
    /** The ground. */
    private final Terrain terrain;
    /** The altitude where the avalanches stop, in meters. */
    private final double lowest;
    /** The ways found. */
    private final List<SlidePath> paths = new ArrayList<>();

    /**
     * Create the finder.
     * 
     * @param view The view of the area.
     */
    private SlideFinder(MapView view)
    {
        super();
        this.view = view;
        terrain = view.getTerrain();
        lowest = terrain.getSettings().trees() > 0 ? terrain.getTreeLine() - CLEARED * terrain.getRise() : 0;
    }

    /**
     * Find the ways of an area.
     * 
     * @param view The view of the area.
     * @return The ways.
     */
    static List<SlidePath> find(MapView view)
    {
        final SlideFinder finder = new SlideFinder(view);
        for (int i = 0; i < PLACES * PLACES; i++)
        {
            final int row = i / PLACES;
            final double u = Maths.mix(EDGE, 1 - EDGE, (i % PLACES + row % 2 / 2.0) / PLACES);
            final double v = Maths.mix(EDGE, 1 - EDGE, (double) row / PLACES);
            finder.add(new GroundPoint(u * Terrain.SIZE, v * Terrain.SIZE));
        }
        return finder.paths;
    }

    /**
     * Find the way of the snow that a charge sets off. It stops before the runs and the trails.
     * 
     * @param view The view of the area.
     * @param start Where the charge goes off.
     * @param resort The resort.
     * @return The way, <code>null</code> if it is too short to be seen.
     */
    static SlidePath findBlasted(MapView view, GroundPoint start, Resort resort)
    {
        final List<GroundPoint> points = new SlideFinder(view).follow(start);
        int count = 0;
        while (count < points.size() && isFree(points.get(count), resort))
        {
            count++;
        }
        return (count - 1) * SlidePath.STEP < BLASTED ? null : new SlidePath(points.subList(0, count), view);
    }

    /**
     * Tell whether no run nor trail is close to a place.
     * 
     * @param place The place.
     * @param resort The resort.
     * @return <code>true</code> if none is.
     */
    private static boolean isFree(GroundPoint place, Resort resort)
    {
        return resort.runs().stream().noneMatch(run -> isNear(place, run.path()))
               && resort.trails().stream().noneMatch(trail -> isNear(place, trail.path()));
    }

    /**
     * Tell whether a line is close to a place.
     * 
     * @param place The place.
     * @param line The line.
     * @return <code>true</code> if it is.
     */
    private static boolean isNear(GroundPoint place, Path line)
    {
        return line.getPoint(line.getNearest(place)).getDistance(place) < CLOSE;
    }

    /**
     * Tell whether a way is free of all that the player built or planned.
     * 
     * @param path The way.
     * @param resort The resort.
     * @return <code>true</code> if nothing of it is close.
     */
    static boolean isFree(SlidePath path, Resort resort)
    {
        boolean free = true;
        for (final Run run : resort.runs())
        {
            free = free && !path.isNear(run.path(), SAFE);
        }
        for (final NordicTrail trail : resort.trails())
        {
            free = free && !path.isNear(trail.path(), SAFE);
        }
        for (final Lift lift : resort.lifts())
        {
            free = free && !isNear(path, lift, resort.stations());
        }
        return free;
    }

    /**
     * Tell whether a way comes close to a lift.
     * 
     * @param path The way.
     * @param lift The lift.
     * @param stations The stations of the resort.
     * @return <code>true</code> if it does.
     */
    private static boolean isNear(SlidePath path, Lift lift, List<Station> stations)
    {
        final GroundPoint from = stations.get(lift.from()).getPoint();
        final GroundPoint to = stations.get(lift.to()).getPoint();
        if (lift.middle() == null)
        {
            return path.isNear(from, to, SAFE);
        }
        final GroundPoint middle = lift.middle().getPoint();
        return path.isNear(from, middle, SAFE) || path.isNear(middle, to, SAFE);
    }

    /**
     * Add the way from a place, if the snow can break there.
     * 
     * @param start The place.
     */
    private void add(GroundPoint start)
    {
        final double slope = terrain.getSlope(start.x(), start.y());
        final boolean steep = slope >= STEEP && slope <= SHEER;
        if (steep && getAltitude(start) > lowest && isAway(start) && view.isVisible(start))
        {
            final List<GroundPoint> points = follow(start);
            if ((points.size() - 1) * SlidePath.STEP >= SHORTEST)
            {
                paths.add(new SlidePath(points, view));
            }
        }
    }

    /**
     * Tell whether a place is away from where the other ways start.
     * 
     * @param start The place.
     * @return <code>true</code> if it is.
     */
    private boolean isAway(GroundPoint start)
    {
        for (final SlidePath path : paths)
        {
            if (path.getPoint(0).getDistance(start) < APART)
            {
                return false;
            }
        }
        return true;
    }

    /**
     * Follow the snow down, until the ground is flat or hidden, the forest or a lake.
     * 
     * @param start Where it breaks.
     * @return The points of its way.
     */
    private List<GroundPoint> follow(GroundPoint start)
    {
        final List<GroundPoint> points = new ArrayList<>();
        points.add(start);
        GroundPoint point = start;
        double right = 0;
        double back = 0;
        while (points.size() * SlidePath.STEP <= LONGEST)
        {
            final double u = point.x() / Terrain.SIZE;
            final double v = point.y() / Terrain.SIZE;
            final double downRight = terrain.getSmoothAltitude(u - REACH, v) - terrain.getSmoothAltitude(u + REACH, v);
            final double downBack = terrain.getSmoothAltitude(u, v - REACH) - terrain.getSmoothAltitude(u, v + REACH);
            final double down = Math.max(1, Maths.length(downRight, downBack));
            right = KEPT * right + (1 - KEPT) * downRight / down;
            back = KEPT * back + (1 - KEPT) * downBack / down;
            final double length = Maths.length(right, back);
            final double scale = length > 0 ? 1 / length : 0;
            right *= scale;
            back *= scale;
            final GroundPoint next = new GroundPoint(point.x() + right * SlidePath.STEP,
                                                     point.y() + back * SlidePath.STEP);
            if (length <= 0 || !isOpen(point, next))
            {
                break;
            }
            points.add(next);
            point = next;
        }
        return points;
    }

    /**
     * Tell whether the snow goes on to a place.
     * 
     * @param from Where it is.
     * @param to The place.
     * @return <code>false</code> if it stops before.
     */
    private boolean isOpen(GroundPoint from, GroundPoint to)
    {
        final double u = to.x() / Terrain.SIZE;
        final double v = to.y() / Terrain.SIZE;
        final double altitude = getAltitude(to);
        final boolean inside = Math.min(Math.min(u, 1 - u), Math.min(v, 1 - v)) > EDGE;
        final boolean down = altitude > lowest && altitude <= getAltitude(from);
        return inside && down && terrain.getSlope(to.x(), to.y()) >= FLAT && isSeen(to);
    }

    /**
     * Tell whether the player sees the snow of a place.
     * 
     * @param point The place.
     * @return <code>false</code> if something hides it, or in a lake.
     */
    private boolean isSeen(GroundPoint point)
    {
        return !terrain.isLake(point.x() / Terrain.SIZE, point.y() / Terrain.SIZE) && view.isVisible(point);
    }

    /**
     * Get the altitude of a place.
     * 
     * @param point The place.
     * @return The altitude, in meters.
     */
    private double getAltitude(GroundPoint point)
    {
        return terrain.getAltitude(point.x() / Terrain.SIZE, point.y() / Terrain.SIZE);
    }
}
