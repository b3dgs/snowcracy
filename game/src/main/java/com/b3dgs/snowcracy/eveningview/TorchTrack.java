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
package com.b3dgs.snowcracy.eveningview;

import java.util.List;

import com.b3dgs.snowcracy.evening.Descent;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.GroundPoint;

/**
 * The way of the torches on the picture of the map. The skiers go down in two lines that cross each other, one turn
 * after the other.
 */
final class TorchTrack
{
    /** The length of a turn on the picture, in units of the marks of the map. */
    private static final double TURN = 46;
    /** How far of the middle of the run a turn goes, in units of the marks of the map. */
    private static final double SWAY = 5;
    /** The distance over which the turns start and end, in meters. */
    private static final double CALM = 120;

    /** The columns of the points, in pixels of the picture. */
    private final double[] xs;
    /** The lines of the points, in pixels of the picture. */
    private final double[] ys;
    /** The distance on the ground from the top to each point, in meters. */
    private final double[] distances;
    /** The distance on the picture from the top to each point, in pixels. */
    private final double[] lengths;
    /** Whether each point is seen, not behind the mountain. */
    private final boolean[] seen;

    /**
     * Draw a way.
     * 
     * @param view The view of the area.
     * @param descent The way.
     */
    TorchTrack(MapView view, Descent descent)
    {
        super();
        final List<GroundPoint> points = descent.points();
        xs = new double[points.size()];
        ys = new double[points.size()];
        distances = new double[points.size()];
        lengths = new double[points.size()];
        seen = new boolean[points.size()];
        for (int i = 0; i < xs.length; i++)
        {
            final GroundPoint point = points.get(i);
            xs[i] = view.getX(point);
            ys[i] = view.getY(point);
            seen[i] = view.isVisible(point);
            if (i > 0)
            {
                distances[i] = distances[i - 1] + point.getDistance(points.get(i - 1));
                lengths[i] = lengths[i - 1] + Math.hypot(xs[i] - xs[i - 1], ys[i] - ys[i - 1]);
            }
        }
    }

    /**
     * Get the length of the way.
     * 
     * @return The length on the ground, in meters.
     */
    double getLength()
    {
        return distances[distances.length - 1];
    }

    /**
     * Find the place of a torch.
     * 
     * @param distance The distance from the top, in meters.
     * @param side 1 or -1, for one line of skiers or the other.
     * @param unit The unit of the marks of the map, in pixels of the picture.
     * @param place The place, filled.
     */
    void locate(double distance, int side, double unit, Place place)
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
        final double share = Maths.clamp((distance - distances[low]) / step, 0, 1);
        final double width = Math.max(Double.MIN_NORMAL, lengths[high] - lengths[low]);
        final double phase = 2 * Math.PI * Maths.mix(lengths[low], lengths[high], share) / (TURN * unit);
        final double ends = Maths.clamp(Math.min(distance, getLength() - distance) / CALM, 0, 1);
        final double sway = side * ends * SWAY * unit * Maths.sin(phase);
        place.x = Maths.mix(xs[low], xs[high], share) - sway * (ys[high] - ys[low]) / width;
        place.y = Maths.mix(ys[low], ys[high], share) + sway * (xs[high] - xs[low]) / width;
        place.right = (xs[high] - xs[low]) / width - side * ends * Maths.cos(phase) * (ys[high] - ys[low]) / width > 0;
        place.seen = seen[share < 1.0 / 2 ? low : high];
    }

    /**
     * Where a torch is on the picture, filled again and again so that nothing is created for each frame.
     */
    static final class Place
    {
        /** The column, in pixels of the picture. */
        private double x;
        /** The line, in pixels of the picture. */
        private double y;
        /** Whether the skier goes to the right. */
        private boolean right;
        /** Whether it is seen, not behind the mountain. */
        private boolean seen;

        /**
         * Create a place.
         */
        Place()
        {
            super();
        }

        /**
         * Get the column.
         * 
         * @return The column, in pixels of the picture.
         */
        double getX()
        {
            return x;
        }

        /**
         * Get the line.
         * 
         * @return The line, in pixels of the picture.
         */
        double getY()
        {
            return y;
        }

        /**
         * Tell where the skier goes.
         * 
         * @return <code>true</code> to the right.
         */
        boolean isRight()
        {
            return right;
        }

        /**
         * Tell whether it is seen.
         * 
         * @return <code>false</code> behind the mountain.
         */
        boolean isSeen()
        {
            return seen;
        }
    }
}
