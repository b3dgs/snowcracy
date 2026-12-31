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
package com.b3dgs.snowcracy.traffic;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.road.CarPark;
import com.b3dgs.snowcracy.road.RoadMap;

/**
 * The road on the picture of the map, from its edge through the car park of the valley and the town to the heights.
 */
final class Way
{
    /** The column of each point of the picture. */
    private final double[] xs;
    /** The line of each point. */
    private final double[] ys;
    /** How far each point is from the start, in meters. */
    private final double[] distances;
    /** Whether each point is seen, not behind the mountain. */
    private final boolean[] seen;
    /** The point of the car park of the valley. */
    private final int valley;
    /** The point of the town. */
    private final int town;

    /**
     * Draw the road.
     * 
     * @param view The map.
     * @param map Where the roads are.
     */
    Way(MapView view, RoadMap map)
    {
        super();
        final List<GroundPoint> points = new ArrayList<>(map.getRoad(CarPark.VALLEY));
        valley = map.has(CarPark.VALLEY) ? map.getLot(CarPark.VALLEY) : 0;
        town = Math.max(0, points.size() - 1);
        points.addAll(map.getRoad(CarPark.HEIGHTS));
        xs = new double[points.size()];
        ys = new double[xs.length];
        distances = new double[xs.length];
        seen = new boolean[xs.length];
        for (int i = 0; i < xs.length; i++)
        {
            final GroundPoint point = points.get(i);
            xs[i] = view.getX(point);
            ys[i] = view.getY(point);
            seen[i] = view.isVisible(point);
            distances[i] = i == 0 ? 0 : distances[i - 1] + point.getDistance(points.get(i - 1));
        }
    }

    /**
     * Tell whether there is no road.
     * 
     * @return <code>true</code> if there is none.
     */
    boolean isEmpty()
    {
        return xs.length < 2;
    }

    /**
     * Get how far the car park of the valley is.
     * 
     * @return The distance from the edge of the map, in meters.
     */
    double getValley()
    {
        return distances[valley];
    }

    /**
     * Get how far the town is.
     * 
     * @return The distance from the edge of the map, in meters.
     */
    double getTown()
    {
        return distances[town];
    }

    /**
     * Get how long the road is.
     * 
     * @return The distance of the heights from the edge of the map, in meters.
     */
    double getEnd()
    {
        return distances[distances.length - 1];
    }

    /**
     * Find a place on the road.
     * 
     * @param distance How far it is, in meters.
     * @param place Where to write it.
     */
    void locate(double distance, Place place)
    {
        int low = 0;
        int high = distances.length - 1;
        while (high - low > 1)
        {
            final int middle = (low + high) / 2;
            if (distances[middle] <= distance)
            {
                low = middle;
            }
            else
            {
                high = middle;
            }
        }
        final double step = Math.max(Double.MIN_NORMAL, distances[high] - distances[low]);
        final double part = Maths.clamp((distance - distances[low]) / step, 0, 1);
        final double right = xs[high] - xs[low];
        final double down = ys[high] - ys[low];
        final double length = Math.max(Double.MIN_NORMAL, Math.hypot(right, down));
        place.x = Maths.mix(xs[low], xs[high], part);
        place.y = Maths.mix(ys[low], ys[high], part);
        place.right = right / length;
        place.down = down / length;
        place.seen = seen[low] && seen[high];
    }

    /**
     * A place on the road.
     */
    static final class Place
    {
        /** The column of the picture. */
        double x;
        /** The line of the picture. */
        double y;
        /** How much the road goes to the right there, from -1 to 1. */
        double right;
        /** How much it goes down on the picture, from -1 to 1. */
        double down;
        /** Whether it is seen. */
        boolean seen;

        /**
         * Create a place.
         */
        Place()
        {
            super();
        }
    }
}
