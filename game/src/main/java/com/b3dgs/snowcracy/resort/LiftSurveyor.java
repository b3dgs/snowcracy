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

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Measures the lifts the player draws, and tells which ones the ground allows.
 */
final class LiftSurveyor
{
    // CHECKSTYLE OFF: MagicNumber (limits of a lift, each read once beside what it limits)

    /** The points of the ground looked at under a cable. */
    private static final int POINTS = 24;

    /** The ground. */
    private final Survey survey;

    /**
     * Create the surveyor.
     * 
     * @param survey The ground.
     */
    LiftSurveyor(Survey survey)
    {
        super();
        this.survey = survey;
    }

    /**
     * Measure a lift. It goes up, whichever end was drawn first.
     * 
     * @param first One end.
     * @param second The other end.
     * @param resort The resort.
     * @return The lift.
     */
    LiftDraft measure(GroundPoint first, GroundPoint second, Resort resort)
    {
        final boolean up = getAltitude(first) <= getAltitude(second);
        final GroundPoint from = up ? first : second;
        final GroundPoint to = up ? second : first;
        final double distance = from.getDistance(to);
        final double rise = getAltitude(to) - getAltitude(from);
        final double length = Maths.length(distance, rise);
        final boolean fromTown = from.isSame(resort.stations().get(0).getPoint());
        return new LiftDraft(createStation(from),
                             createStation(to),
                             LiftType.of(length, rise, fromTown),
                             length,
                             rise,
                             getProblem(from, to, rise / Math.max(1, distance), resort));
    }

    /**
     * Create a station.
     * 
     * @param point Its place.
     * @return The station.
     */
    private Station createStation(GroundPoint point)
    {
        return new Station(point.x(), point.y(), getAltitude(point));
    }

    /**
     * Get the altitude of a point.
     * 
     * @param point The point.
     * @return The altitude, in meters.
     */
    private double getAltitude(GroundPoint point)
    {
        return survey.getTerrain().getAltitude(point.x() / Terrain.SIZE, point.y() / Terrain.SIZE);
    }

    /**
     * Get what forbids a lift.
     * 
     * @param from The bottom.
     * @param to The top.
     * @param slope Its slope, its rise for a distance of 1.
     * @param resort The resort.
     * @return The problem.
     */
    private Problem getProblem(GroundPoint from, GroundPoint to, double slope, Resort resort)
    {
        final double distance = from.getDistance(to);
        final Problem problem;
        if (distance < 200)
        {
            problem = Problem.SHORT;
        }
        else if (survey.isBlocked(from.toCell()) || survey.isBlocked(to.toCell()))
        {
            problem = Problem.GROUND;
        }
        else if (distance > 4500)
        {
            problem = Problem.LONG;
        }
        else if (slope < 0.05)
        {
            problem = Problem.FLAT;
        }
        else if (slope > 1)
        {
            problem = Problem.STEEP;
        }
        else if (!isOverGround(from, to))
        {
            problem = Problem.CABLE;
        }
        else
        {
            problem = isCrossing(from, to, resort) ? Problem.CROSSING : Problem.NONE;
        }
        return problem;
    }

    /**
     * Tell whether the towers can carry the cable over the ground: a straight line between the stations stays above it,
     * but for the height that the shape of the line takes up.
     * 
     * @param from The bottom.
     * @param to The top.
     * @return <code>true</code> if they can.
     */
    private boolean isOverGround(GroundPoint from, GroundPoint to)
    {
        final double bottom = getAltitude(from);
        final double top = getAltitude(to);
        for (int i = 1; i < POINTS; i++)
        {
            final double share = i / (double) POINTS;
            final GroundPoint point = new GroundPoint(Maths.mix(from.x(), to.x(), share),
                                                      Maths.mix(from.y(), to.y(), share));
            if (getAltitude(point) > Maths.mix(bottom, top, share) + 60)
            {
                return false;
            }
        }
        return true;
    }

    /**
     * Tell whether a lift crosses another one, or goes along it from the same station.
     * 
     * @param from The bottom.
     * @param to The top.
     * @param resort The resort.
     * @return <code>true</code> if it does.
     */
    private static boolean isCrossing(GroundPoint from, GroundPoint to, Resort resort)
    {
        for (final Lift lift : resort.lifts())
        {
            final GroundPoint bottom = resort.stations().get(lift.from()).getPoint();
            final GroundPoint top = resort.stations().get(lift.to()).getPoint();
            final boolean crossed = getSide(from, to, bottom) * getSide(from, to, top) < 0
                                    && getSide(bottom, top, from) * getSide(bottom, top, to) < 0;
            if (crossed || isAlong(from, to, bottom, top) || isAlong(to, from, top, bottom))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Tell whether two lifts leave the same station side by side.
     * 
     * @param start The start of the first.
     * @param end The end of the first.
     * @param otherStart The start of the second.
     * @param otherEnd The end of the second.
     * @return <code>true</code> if they do.
     */
    private static boolean isAlong(GroundPoint start, GroundPoint end, GroundPoint otherStart, GroundPoint otherEnd)
    {
        return start.isSame(otherStart)
               && Maths.turn(Maths.angle(end.y() - start.y(), end.x() - start.x()),
                             Maths.angle(otherEnd.y() - start.y(), otherEnd.x() - start.x())) < 0.08;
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
}
