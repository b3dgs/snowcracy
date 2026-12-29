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

/**
 * Measures the lines of the lifts on the plan.
 */
final class LiftLine
{
    /** The angle between two lifts side by side, in radians. */
    private static final double ALONG = 0.08;

    /**
     * Get how much a line turns at its middle.
     * 
     * @param line The points, from the bottom to the top.
     * @return The angle, in degrees, 0 for a straight line.
     */
    static double getTurn(List<GroundPoint> line)
    {
        return line.size() == 2 ? 0
                                : Math.toDegrees(getAngle(line.get(0), line.get(1), line.get(1), line.get(2)));
    }

    /**
     * Tell whether a lift crosses another one, or goes along it from the same station.
     * 
     * @param first The points of the lift.
     * @param second The points of the other.
     * @return <code>true</code> if it does.
     */
    static boolean isCrossing(List<GroundPoint> first, List<GroundPoint> second)
    {
        for (int i = 1; i < first.size(); i++)
        {
            for (int j = 1; j < second.size(); j++)
            {
                if (isCrossing(first.get(i - 1), first.get(i), second.get(j - 1), second.get(j)))
                {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Tell whether a straight line crosses another one, or goes along it from the same point.
     * 
     * @param from The start of the first.
     * @param to The end of the first.
     * @param bottom The start of the second.
     * @param top The end of the second.
     * @return <code>true</code> if it does.
     */
    private static boolean isCrossing(GroundPoint from, GroundPoint to, GroundPoint bottom, GroundPoint top)
    {
        final boolean crossed = getSide(from, to, bottom) * getSide(from, to, top) < 0
                                && getSide(bottom, top, from) * getSide(bottom, top, to) < 0;
        return crossed || isAlong(from, to, bottom, top) || isAlong(to, from, top, bottom);
    }

    /**
     * Tell whether two lines leave the same point side by side.
     * 
     * @param start The start of the first.
     * @param end The end of the first.
     * @param otherStart The start of the second.
     * @param otherEnd The end of the second.
     * @return <code>true</code> if they do.
     */
    private static boolean isAlong(GroundPoint start, GroundPoint end, GroundPoint otherStart, GroundPoint otherEnd)
    {
        return start.isSame(otherStart) && getAngle(start, end, otherStart, otherEnd) < ALONG;
    }

    /**
     * Get the angle between two lines.
     * 
     * @param start The start of the first.
     * @param end The end of the first.
     * @param otherStart The start of the second.
     * @param otherEnd The end of the second.
     * @return The angle, in radians.
     */
    private static double getAngle(GroundPoint start, GroundPoint end, GroundPoint otherStart, GroundPoint otherEnd)
    {
        return Math.abs(Maths.turn(Maths.angle(end.y() - start.y(), end.x() - start.x()),
                                   Maths.angle(otherEnd.y() - otherStart.y(), otherEnd.x() - otherStart.x())));
    }

    /**
     * Get the side of a line a point is on.
     * 
     * @param from The start of the line.
     * @param to The end of the line.
     * @param point The point.
     * @return A number whose sign is the side, 0 at an end of the line.
     */
    private static double getSide(GroundPoint from, GroundPoint to, GroundPoint point)
    {
        if (point.isSame(from) || point.isSame(to))
        {
            return 0;
        }
        return Math.signum((to.x() - from.x()) * (point.y() - from.y())
                           - (to.y() - from.y()) * (point.x() - from.x()));
    }

    /**
     * Private constructor.
     */
    private LiftLine()
    {
        throw new UnsupportedOperationException();
    }
}
