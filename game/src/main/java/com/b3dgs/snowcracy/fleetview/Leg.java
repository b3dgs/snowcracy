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

import java.util.List;

import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.GroundPoint;

/**
 * A part of the night of a snow groomer: a run it grooms, or a way it only follows. Its places are those of the
 * picture of the area.
 */
final class Leg
{
    /** Whether the snow is groomed. */
    private final boolean work;
    /** The column of each point, in pixels of the picture. */
    private final double[] xs;
    /** The line of each point, in pixels of the picture. */
    private final double[] ys;
    /** The distance to each point, in meters. */
    private final double[] distances;
    /** Whether nothing hides each point. */
    private final boolean[] visible;
    /** When it starts, in hours since the groomer left. */
    private double start;
    /** How long it lasts, in hours. */
    private double duration;

    /**
     * Create a part of a night.
     * 
     * @param view The view of the area.
     * @param points The points followed, two at least.
     * @param work Whether the snow is groomed.
     */
    Leg(MapView view, List<GroundPoint> points, boolean work)
    {
        super();
        this.work = work;
        final int count = points.size();
        xs = new double[count];
        ys = new double[count];
        distances = new double[count];
        visible = new boolean[count];
        for (int i = 0; i < count; i++)
        {
            final GroundPoint point = points.get(i);
            xs[i] = view.getX(point);
            ys[i] = view.getY(point);
            visible[i] = view.isVisible(point);
            distances[i] = i == 0 ? 0 : distances[i - 1] + point.getDistance(points.get(i - 1));
        }
    }

    /**
     * Give it its time.
     * 
     * @param from When it starts, in hours since the groomer left.
     * @param hours How long it lasts, in hours.
     */
    void setTime(double from, double hours)
    {
        start = from;
        duration = hours;
    }

    /**
     * Tell whether the snow is groomed.
     * 
     * @return <code>true</code> if it is, <code>false</code> on the way to a run.
     */
    boolean isWork()
    {
        return work;
    }

    /**
     * Get its length.
     * 
     * @return The length, in meters.
     */
    double getLength()
    {
        return distances[distances.length - 1];
    }

    /**
     * Get when it ends.
     * 
     * @return The time, in hours since the groomer left.
     */
    double getEnd()
    {
        return start + duration;
    }

    /**
     * Get how much of it is done.
     * 
     * @param hours The time, in hours since the groomer left.
     * @return The share, from 0 to 1.
     */
    double getShare(double hours)
    {
        return duration > 0 ? Maths.clamp((hours - start) / duration, 0, 1) : 1;
    }

    /**
     * Get the number of its points.
     * 
     * @return The count.
     */
    int size()
    {
        return xs.length;
    }

    /**
     * Get the column of a point.
     * 
     * @param index The index of the point.
     * @return The column, in pixels of the picture.
     */
    double getX(int index)
    {
        return xs[index];
    }

    /**
     * Get the line of a point.
     * 
     * @param index The index of the point.
     * @return The line, in pixels of the picture.
     */
    double getY(int index)
    {
        return ys[index];
    }

    /**
     * Tell whether nothing hides a point.
     * 
     * @param index The index of the point.
     * @return <code>true</code> if it is seen.
     */
    boolean isVisible(int index)
    {
        return visible[index];
    }

    /**
     * Get the last point before a place.
     * 
     * @param share Where the place is, from 0 to 1.
     * @return Its index, never the one of the last point.
     */
    int getIndex(double share)
    {
        final double distance = share * getLength();
        int index = 0;
        while (index < distances.length - 2 && distances[index + 1] < distance)
        {
            index++;
        }
        return index;
    }

    /**
     * Get how far a place is between two points.
     * 
     * @param index The index of the first point.
     * @param share Where the place is, from 0 to 1.
     * @return The share of the way to the next point, from 0 to 1.
     */
    double getPart(int index, double share)
    {
        final double length = distances[index + 1] - distances[index];
        return length > 0 ? Maths.clamp((share * getLength() - distances[index]) / length, 0, 1) : 0;
    }
}
