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
package com.b3dgs.snowcracy.resort;

import java.util.List;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Reads the ground under the line of a lift.
 */
final class LiftGround
{
    // CHECKSTYLE OFF: MagicNumber (limits of the ground, each read once beside what it limits)

    /** The points of the ground looked at under a cable. */
    private static final int POINTS = 24;
    /** The distance between the points looked at on the way of the skiers, in meters. */
    private static final double STEP = 60;

    /** The ground. */
    private final Survey survey;

    /**
     * Create the reader.
     * 
     * @param survey The ground.
     */
    LiftGround(Survey survey)
    {
        super();
        this.survey = survey;
    }

    /**
     * Create a station.
     * 
     * @param point Its place.
     * @return The station.
     */
    Station createStation(GroundPoint point)
    {
        return new Station(point.x(), point.y(), getAltitude(point));
    }

    /**
     * Get the altitude of a point.
     * 
     * @param point The point.
     * @return The altitude, in meters.
     */
    double getAltitude(GroundPoint point)
    {
        return survey.getTerrain().getAltitude(point.x() / Terrain.SIZE, point.y() / Terrain.SIZE);
    }

    /**
     * Tell whether nothing can be built on one of the points of a line.
     * 
     * @param line The points.
     * @return <code>true</code> if one is on water, on a cliff or at the edge of the area.
     */
    boolean isBlocked(List<GroundPoint> line)
    {
        return line.stream().anyMatch(point -> survey.isBlocked(point.toCell()));
    }

    /**
     * Tell whether the towers can carry the cable over the ground: a straight line between the stations stays above it,
     * but for the height that the shape of the line takes up.
     * 
     * @param line The points of the lift.
     * @return <code>true</code> if they can.
     */
    boolean isUnderCable(List<GroundPoint> line)
    {
        for (int i = 1; i < line.size(); i++)
        {
            final double bottom = getAltitude(line.get(i - 1));
            final double top = getAltitude(line.get(i));
            for (int j = 1; j < POINTS; j++)
            {
                final double share = j / (double) POINTS;
                final double cable = Maths.mix(bottom, top, share) + 60;
                if (getAltitude(mix(line.get(i - 1), line.get(i), share)) > cable)
                {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Tell whether skiers can be pulled on the snow under a line: it never goes down much, is never too steep, and
     * passes on no water and no cliff.
     * 
     * @param line The points of the lift.
     * @param maxSlope The steepest slope, its rise for a distance of 1.
     * @return <code>true</code> if they can.
     */
    boolean isSnowWay(List<GroundPoint> line, double maxSlope)
    {
        for (int i = 1; i < line.size(); i++)
        {
            final double distance = line.get(i - 1).getDistance(line.get(i));
            final int count = Math.max(1, (int) Math.round(distance / STEP));
            GroundPoint before = line.get(i - 1);
            for (int j = 1; j <= count; j++)
            {
                final GroundPoint point = mix(line.get(i - 1), line.get(i), j / (double) count);
                final double slope = (getAltitude(point) - getAltitude(before)) * count / Math.max(1, distance);
                if (slope > maxSlope || slope < -0.08 || survey.isBlocked(point.toCell()))
                {
                    return false;
                }
                before = point;
            }
        }
        return true;
    }

    /**
     * Get a point between two others.
     * 
     * @param from The first.
     * @param to The second.
     * @param share The share of the way.
     * @return The point.
     */
    private static GroundPoint mix(GroundPoint from, GroundPoint to, double share)
    {
        return new GroundPoint(Maths.mix(from.x(), to.x(), share), Maths.mix(from.y(), to.y(), share));
    }
}
