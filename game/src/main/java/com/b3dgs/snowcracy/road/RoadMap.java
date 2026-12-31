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
package com.b3dgs.snowcracy.road;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Station;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Where the cars go on the map: the road from the valley to the town, the one that climbs above it, and the car parks
 * beside them.
 */
public final class RoadMap
{
    /** The index when no station is near. */
    public static final int NOWHERE = -1;
    /** How far two roads that meet can be, in meters. */
    private static final double MEET = 160;
    /** The least climb of the road to the heights, in meters. */
    private static final double CLIMB = 100;
    /** How far from the town the car park of the valley is, so that one look at the map shows both, in meters. */
    private static final double FAR = 1200;

    /** The ground. */
    private final Terrain terrain;
    /** The place of the town. */
    private final GroundPoint town;
    /** The road from the edge of the map to the town. */
    private final List<GroundPoint> valley;
    /** The road from the town to the heights. */
    private final List<GroundPoint> heights;
    /** The road that leaves the map on the other side. */
    private final List<GroundPoint> away;
    /** The point of the road of the valley where the car park is. */
    private final int lot;

    /**
     * Find the roads.
     * 
     * @param resort The resort.
     * @param terrain Its ground.
     */
    public RoadMap(Resort resort, Terrain terrain)
    {
        super();
        this.terrain = terrain;
        town = resort.stations().get(0).getPoint();
        List<GroundPoint> up = List.of();
        List<GroundPoint> low = List.of();
        List<GroundPoint> other = List.of();
        for (final Path road : resort.town().roads())
        {
            final List<GroundPoint> way = getWay(road, resort.town().roads());
            if (way.size() > 1)
            {
                final double rise = getRise(way);
                if (rise > CLIMB)
                {
                    up = getRise(up) > rise ? up : way;
                }
                else if (low.isEmpty() || rise < getRise(low))
                {
                    other = low;
                    low = way;
                }
                else
                {
                    other = way;
                }
            }
        }
        heights = up;
        valley = new ArrayList<>(low);
        Collections.reverse(valley);
        away = other;
        lot = findLot();
    }

    /**
     * Get the way of a road from the town, through the one that comes down from it if it starts in the valley.
     * 
     * @param road The road.
     * @param roads All the roads.
     * @return The way, empty if it does not come from the town or only links it to another road.
     */
    private List<GroundPoint> getWay(Path road, List<Path> roads)
    {
        final List<GroundPoint> way = new ArrayList<>();
        final GroundPoint start = road.getPoint(0);
        if (start.getDistance(town) <= MEET)
        {
            final GroundPoint end = road.getPoint(road.size() - 1);
            // The one that comes down from the town is a part of those that start at its foot.
            if (roads.stream().noneMatch(next -> next != road && next.getPoint(0).getDistance(end) <= MEET))
            {
                add(way, road);
            }
        }
        else
        {
            for (final Path before : roads)
            {
                if (way.isEmpty()
                    && before.getPoint(0).getDistance(town) <= MEET
                    && before.getPoint(before.size() - 1).getDistance(start) <= MEET)
                {
                    add(way, before);
                    add(way, road);
                }
            }
        }
        return way;
    }

    /**
     * Add the points of a road to a way.
     * 
     * @param way The way.
     * @param road The road.
     */
    private static void add(List<GroundPoint> way, Path road)
    {
        for (int i = 0; i < road.size(); i++)
        {
            way.add(road.getPoint(i));
        }
    }

    /**
     * Get how high a way goes above the town.
     * 
     * @param way The way.
     * @return The altitude of its end over the one of the town, in meters.
     */
    private double getRise(List<GroundPoint> way)
    {
        return way.isEmpty() ? 0 : getAltitude(way.get(way.size() - 1)) - getAltitude(town);
    }

    /**
     * Find where the car park of the valley is: near enough to be seen with the town.
     * 
     * @return The point of the road.
     */
    private int findLot()
    {
        int found = 0;
        while (found < valley.size() - 1 && valley.get(found).getDistance(town) > FAR)
        {
            found++;
        }
        return found;
    }

    /**
     * Get the altitude of a place.
     * 
     * @param point The place.
     * @return The altitude, in meters.
     */
    private double getAltitude(GroundPoint point)
    {
        return terrain.getAltitude(Maths.clamp(point.x() / Terrain.SIZE, 0, 1),
                                   Maths.clamp(point.y() / Terrain.SIZE, 0, 1));
    }

    /**
     * Tell whether there is a road to a car park.
     * 
     * @param park The car park.
     * @return <code>true</code> if there is.
     */
    public boolean has(CarPark park)
    {
        return !getRoad(park).isEmpty();
    }

    /**
     * Get the road that leads to a car park and to the town, in the direction of the cars that come.
     * 
     * @param park The car park.
     * @return The points of the road from the edge of the map to the town for the valley, from the town to its end for
     *         the heights, empty if there is no road.
     */
    public List<GroundPoint> getRoad(CarPark park)
    {
        return park == CarPark.VALLEY ? valley : heights;
    }

    /**
     * Get the road that leaves the town on the other side.
     * 
     * @return Its points from the town, empty if there is none.
     */
    public List<GroundPoint> getAway()
    {
        return away;
    }

    /**
     * Get the point of its road where a car park is.
     * 
     * @param park The car park.
     * @return The point.
     */
    public int getLot(CarPark park)
    {
        return park == CarPark.VALLEY ? lot : heights.size() - 1;
    }

    /**
     * Get the place of a car park.
     * 
     * @param park The car park, which {@link #has has} a road.
     * @return The place.
     */
    public GroundPoint getPlace(CarPark park)
    {
        return getRoad(park).get(getLot(park));
    }

    /**
     * Get the place of the town.
     * 
     * @return The place.
     */
    public GroundPoint getTown()
    {
        return town;
    }

    /**
     * Get the altitude of a car park.
     * 
     * @param park The car park, which {@link #has has} a road.
     * @return The altitude, in meters.
     */
    public double getAltitude(CarPark park)
    {
        return getAltitude(getPlace(park));
    }

    /**
     * Find the foot of a lift that can be reached on foot from the heights.
     * 
     * @param resort The resort, with the lifts as they are.
     * @param reach The longest walk, in meters.
     * @return The index of the nearest station, {@link #NOWHERE} if there is none.
     */
    public int findEntrance(Resort resort, double reach)
    {
        int found = NOWHERE;
        if (has(CarPark.HEIGHTS))
        {
            final GroundPoint place = getPlace(CarPark.HEIGHTS);
            double best = reach;
            for (int i = 0; i < resort.lifts().size(); i++)
            {
                final int foot = resort.lifts().get(i).from();
                final Station station = resort.stations().get(foot);
                final double distance = station.getPoint().getDistance(place);
                if (foot > 0 && distance <= best)
                {
                    best = distance;
                    found = foot;
                }
            }
        }
        return found;
    }
}
