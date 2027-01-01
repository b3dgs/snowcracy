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
package com.b3dgs.snowcracy.crowd;

import java.util.List;

import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.LiftFamily;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.visitors.Leg;

/**
 * The line of a leg on the picture of the map.
 */
final class Track
{
    /** The points for each one of the line of a run, as it is drawn. */
    private static final int BENDS = 4;
    /** The points of a cable. */
    private static final int CABLE = 24;

    /** The columns of the points, in pixels of the picture. */
    private final double[] xs;
    /** The lines of the points, in pixels of the picture. */
    private final double[] ys;
    /** The distance on the ground from the first point to each one, in meters. */
    private final double[] distances;
    /** Whether each point is seen, not behind the mountain. */
    private final boolean[] seen;
    /** The family of the lift, <code>null</code> for a run. */
    private final LiftFamily family;

    /**
     * Draw the line of a leg.
     * 
     * @param view The view of the area.
     * @param resort The resort.
     * @param leg The leg.
     */
    Track(MapView view, Resort resort, Leg leg)
    {
        this(view,
             leg.isRun() ? getPoints(leg) : getPoints(resort, leg),
             leg.isRun() ? null : resort.lifts().get(leg.index()).type().getFamily());
    }

    /**
     * Create the line of a cross-country ski trail.
     * 
     * @param view The view of the area.
     * @param path The line.
     */
    Track(MapView view, Path path)
    {
        this(view, getPoints(path, 0, path.size() - 1), null);
    }

    /**
     * Create the line.
     * 
     * @param view The view of the area.
     * @param points Its points.
     * @param family The family of the lift, <code>null</code> on the snow.
     */
    private Track(MapView view, GroundPoint[] points, LiftFamily family)
    {
        super();
        this.family = family;
        xs = new double[points.length];
        ys = new double[points.length];
        distances = new double[points.length];
        seen = new boolean[points.length];
        for (int i = 0; i < points.length; i++)
        {
            xs[i] = view.getX(points[i]);
            ys[i] = view.getY(points[i]);
            seen[i] = family != null || view.isVisible(points[i]);
            distances[i] = i == 0 ? 0 : distances[i - 1] + points[i].getDistance(points[i - 1]);
        }
    }

    /**
     * Get the points of a part of a run.
     * 
     * @param leg The leg.
     * @return The points.
     */
    private static GroundPoint[] getPoints(Leg leg)
    {
        return getPoints(leg.path(), leg.first(), leg.last());
    }

    /**
     * Get the points of a part of a line, rounder.
     * 
     * @param path The line.
     * @param first The first point.
     * @param last The last point.
     * @return The points.
     */
    private static GroundPoint[] getPoints(Path path, int first, int last)
    {
        final Path bent = path.bend(BENDS);
        final GroundPoint[] points = new GroundPoint[(last - first) * BENDS + 1];
        for (int i = 0; i < points.length; i++)
        {
            points[i] = bent.getPoint(first * BENDS + i);
        }
        return points;
    }

    /**
     * Get the points of a ride.
     * 
     * @param resort The resort.
     * @param leg The leg.
     * @return The points.
     */
    private static GroundPoint[] getPoints(Resort resort, Leg leg)
    {
        final Lift lift = resort.lifts().get(leg.index());
        final List<GroundPoint> line = resort.getLine(lift);
        final int last = line.size() - 1;
        if (lift.type().getFamily() == LiftFamily.CARPET)
        {
            // Its tunnel is drawn straight.
            return new GroundPoint[] {line.get(0), line.get(last)};
        }
        final GroundPoint[] ends = switch (leg.kind())
        {
            case LOWER -> new GroundPoint[] {line.get(0), line.get(1)};
            case UPPER -> new GroundPoint[] {line.get(1), line.get(last)};
            case DOWN_LOWER -> new GroundPoint[] {line.get(1), line.get(0)};
            case DOWN_UPPER -> new GroundPoint[] {line.get(last), line.get(1)};
            case DOWN -> last == 1 ? new GroundPoint[] {line.get(1), line.get(0)}
                                   : new GroundPoint[] {line.get(last), line.get(1), line.get(0)};
            default -> line.toArray(new GroundPoint[0]);
        };
        final GroundPoint[] points = new GroundPoint[(ends.length - 1) * CABLE + 1];
        for (int i = 0; i < points.length; i++)
        {
            final int part = Math.min(i / CABLE, ends.length - 2);
            final double share = (double) (i - part * CABLE) / CABLE;
            points[i] = new GroundPoint(Maths.mix(ends[part].x(), ends[part + 1].x(), share),
                                        Maths.mix(ends[part].y(), ends[part + 1].y(), share));
        }
        return points;
    }

    /**
     * Get the family of the lift.
     * 
     * @return The family, <code>null</code> for a run.
     */
    LiftFamily getFamily()
    {
        return family;
    }

    /**
     * Get the column of an end.
     * 
     * @param end 0 for the first point, 1 for the last one.
     * @return The column, in pixels of the picture.
     */
    double getX(int end)
    {
        return xs[end * (xs.length - 1)];
    }

    /**
     * Get the line of an end.
     * 
     * @param end 0 for the first point, 1 for the last one.
     * @return The line, in pixels of the picture.
     */
    double getY(int end)
    {
        return ys[end * (ys.length - 1)];
    }

    /**
     * Get the number of points.
     * 
     * @return The count.
     */
    int count()
    {
        return xs.length;
    }

    /**
     * Get the column of a point.
     * 
     * @param index The index of the point.
     * @return The column, in pixels of the picture.
     */
    double getPointX(int index)
    {
        return xs[index];
    }

    /**
     * Get the line of a point.
     * 
     * @param index The index of the point.
     * @return The line, in pixels of the picture.
     */
    double getPointY(int index)
    {
        return ys[index];
    }

    /**
     * Get the part of the way done at a point.
     * 
     * @param index The index of the point.
     * @return From 0 to 1.
     */
    double getPointShare(int index)
    {
        return distances[index] / Math.max(Double.MIN_NORMAL, getLength());
    }

    /**
     * Tell whether a point is seen.
     * 
     * @param index The index of the point.
     * @return <code>false</code> behind the mountain.
     */
    boolean isPointSeen(int index)
    {
        return seen[index];
    }

    /**
     * Get the length.
     * 
     * @return The length on the ground, in meters.
     */
    double getLength()
    {
        return distances[distances.length - 1];
    }

    /**
     * Find a place.
     * 
     * @param share The part of the way that is done, from 0 to 1.
     * @param spot The place, filled.
     */
    void locate(double share, Spot spot)
    {
        final double distance = Maths.clamp(share, 0, 1) * getLength();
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
        final double part = (distance - distances[low]) / step;
        spot.x = Maths.mix(xs[low], xs[high], part);
        spot.y = Maths.mix(ys[low], ys[high], part);
        spot.right = xs[high] >= xs[low];
        spot.seen = seen[part < 1.0 / 2 ? low : high];
        spot.family = family;
    }
}
