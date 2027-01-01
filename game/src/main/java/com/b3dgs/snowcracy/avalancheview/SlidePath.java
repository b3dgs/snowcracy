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

import java.util.List;

import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.terrain.Terrain;
import com.b3dgs.snowcracy.weather.Snowpack;

/**
 * A way an avalanche can take down the mountain, on the ground and on the picture.
 */
final class SlidePath
{
    /** The distance between two points, in meters. */
    static final double STEP = 25;
    /** The distance on both sides of a point to measure the picture, in meters. */
    private static final double REACH = 50;

    /** The points, the highest first. */
    private final List<GroundPoint> points;
    /** The ground. */
    private final Terrain terrain;
    /** The column of each point, in pixels of the picture. */
    private final double[] xs;
    /** The line of each point, in pixels of the picture. */
    private final double[] ys;
    /** The pixels of a meter across, in the middle of the way. */
    private final double scale;

    /**
     * Create a way.
     * 
     * @param points Its points, the highest first, each {@link #STEP} away from the one before.
     * @param view The view of the area.
     */
    SlidePath(List<GroundPoint> points, MapView view)
    {
        super();
        this.points = List.copyOf(points);
        terrain = view.getTerrain();
        xs = new double[points.size()];
        ys = new double[points.size()];
        for (int i = 0; i < xs.length; i++)
        {
            xs[i] = view.getX(points.get(i));
            ys[i] = view.getY(points.get(i));
        }
        final GroundPoint middle = points.get(xs.length / 2);
        scale = (view.getX(new GroundPoint(middle.x() + REACH, middle.y()))
                 - view.getX(new GroundPoint(middle.x() - REACH, middle.y())))
                / (2 * REACH);
    }

    /**
     * Get the number of points.
     * 
     * @return The count.
     */
    int size()
    {
        return xs.length;
    }

    /**
     * Get a point.
     * 
     * @param index Its index.
     * @return The point on the ground.
     */
    GroundPoint getPoint(int index)
    {
        return points.get(index);
    }

    /**
     * Get the pixels of the picture for a meter across.
     * 
     * @return The pixels.
     */
    double getScale()
    {
        return scale;
    }

    /**
     * Get the column of a place.
     * 
     * @param distance How far down the way it is, in meters.
     * @return The column, in pixels of the picture.
     */
    double getX(double distance)
    {
        return get(xs, distance);
    }

    /**
     * Get the line of a place.
     * 
     * @param distance How far down the way it is, in meters.
     * @return The line, in pixels of the picture.
     */
    double getY(double distance)
    {
        return get(ys, distance);
    }

    /**
     * Read a place between two points.
     * 
     * @param values The place of each point.
     * @param distance How far down the way it is, in meters.
     * @return The place.
     */
    private static double get(double[] values, double distance)
    {
        final double place = Maths.clamp(distance / STEP, 0, values.length - 1.0);
        final int index = Math.min((int) place, values.length - 2);
        return Maths.mix(values[index], values[index + 1], place - index);
    }

    /**
     * Get how far the snow goes down the way.
     * 
     * @param snowpack The snow.
     * @param start The snow needed where it breaks, in centimeters.
     * @param end The snow needed further down, in centimeters.
     * @return The distance, in meters, 0 if nothing can slide.
     */
    double getSnowLength(Snowpack snowpack, double start, double end)
    {
        if (getDepth(snowpack, 0) < start)
        {
            return 0;
        }
        int last = 0;
        while (last < xs.length - 1 && getDepth(snowpack, last + 1) >= end)
        {
            last++;
        }
        return last * STEP;
    }

    /**
     * Get the snow on a point.
     * 
     * @param snowpack The snow.
     * @param index The index of the point.
     * @return The snow, in centimeters.
     */
    private double getDepth(Snowpack snowpack, int index)
    {
        final GroundPoint point = points.get(index);
        final double altitude = terrain.getAltitude(point.x() / Terrain.SIZE, point.y() / Terrain.SIZE);
        final Exposure exposure = terrain.getExposure(point.x(), point.y());
        return snowpack.getDepth(altitude, exposure);
    }

    /**
     * Tell whether the way comes close to another one.
     * 
     * @param other The other way, <code>null</code> for none.
     * @param distance How close, in meters.
     * @return <code>true</code> if it does.
     */
    boolean isNear(SlidePath other, double distance)
    {
        boolean near = false;
        for (int i = 0; other != null && !near && i < other.size(); i++)
        {
            near = isNear(other.getPoint(i).x(), other.getPoint(i).y(), distance);
        }
        return near;
    }

    /**
     * Tell whether the way comes close to a line of the resort.
     * 
     * @param line The line.
     * @param distance How close, in meters.
     * @return <code>true</code> if it does.
     */
    boolean isNear(Path line, double distance)
    {
        for (int i = 0; i < line.size(); i++)
        {
            if (isNear(line.getX(i), line.getY(i), distance))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Tell whether the way comes close to a straight cable.
     * 
     * @param from An end.
     * @param to The other end.
     * @param distance How close, in meters.
     * @return <code>true</code> if it does.
     */
    boolean isNear(GroundPoint from, GroundPoint to, double distance)
    {
        final int parts = 1 + (int) (from.getDistance(to) / distance);
        for (int i = 0; i <= parts; i++)
        {
            final double share = (double) i / parts;
            if (isNear(Maths.mix(from.x(), to.x(), share), Maths.mix(from.y(), to.y(), share), distance))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Tell whether the way comes close to a place.
     * 
     * @param x The place from left to right, in meters.
     * @param y The place from front to back, in meters.
     * @param distance How close, in meters.
     * @return <code>true</code> if it does.
     */
    private boolean isNear(double x, double y, double distance)
    {
        for (int i = 0; i < points.size(); i += 2)
        {
            if (Maths.length(points.get(i).x() - x, points.get(i).y() - y) < distance)
            {
                return true;
            }
        }
        return false;
    }
}
