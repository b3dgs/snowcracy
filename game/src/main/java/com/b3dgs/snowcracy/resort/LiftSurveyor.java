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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * Measures the lifts the player draws, and tells what forbids them.
 */
final class LiftSurveyor
{
    // CHECKSTYLE OFF: MagicNumber (limits of a lift, each read once beside what it limits)

    /** Reads the ground under the lifts. */
    private final LiftGround ground;
    /** Gives the type that suits a lift. */
    private final LiftAdvisor advisor;

    /**
     * Create the surveyor.
     * 
     * @param survey The ground.
     */
    LiftSurveyor(Survey survey)
    {
        super();
        ground = new LiftGround(survey);
        advisor = new LiftAdvisor(ground);
    }

    /**
     * Measure a lift. It goes up, whichever end was drawn first.
     * 
     * @param points One end, the turn or the mid station if there is one, and the other end.
     * @param wished The type asked, <code>null</code> for the one that suits the lift.
     * @param others The lifts it must not cross.
     * @param resort The resort.
     * @return The lift.
     */
    LiftDraft measure(List<GroundPoint> points, LiftType wished, List<Lift> others, Resort resort)
    {
        final boolean up = ground.getAltitude(points.get(0)) <= ground.getAltitude(points.get(points.size() - 1));
        final List<GroundPoint> line = new ArrayList<>(points);
        if (!up)
        {
            Collections.reverse(line);
        }
        final List<Station> stations = List.of(line.stream().map(ground::createStation).toArray(Station[]::new));
        double length = 0;
        double longest = 0;
        double distance = 0;
        for (int i = 1; i < line.size(); i++)
        {
            final double leg = line.get(i - 1).getDistance(line.get(i));
            distance += leg;
            final double cable = Maths.length(leg, stations.get(i).altitude() - stations.get(i - 1).altitude());
            length += cable;
            longest = Math.max(longest, cable);
        }
        final Station from = stations.get(0);
        final Station to = stations.get(stations.size() - 1);
        final double rise = to.altitude() - from.altitude();
        final boolean fromTown = from.getPoint().isSame(resort.stations().get(0).getPoint());
        final LiftType type = wished == null ? advisor.suggest(line, length, rise, fromTown) : wished;
        final double section = type.getFamily().hasMidStation() ? longest : length;
        Problem problem = getProblem(line, type, section, rise / Math.max(1, distance));
        if (problem == Problem.NONE
            && others.stream().anyMatch(lift -> LiftLine.isCrossing(line, resort.getLine(lift))))
        {
            problem = Problem.CROSSING;
        }
        return new LiftDraft(from, line.size() == 2 ? null : stations.get(1), to, type, length, rise, problem);
    }

    /**
     * Get what forbids a lift where it is.
     * 
     * @param line Its points, from the bottom to the top.
     * @param type Its type.
     * @param section The greatest length of cable between two stations, in meters.
     * @param slope Its slope, its rise for a distance of 1.
     * @return The problem.
     */
    private Problem getProblem(List<GroundPoint> line, LiftType type, double section, double slope)
    {
        final Problem problem;
        if (isShort(line, type.getFamily().isOnGround() ? 80 : 200))
        {
            problem = Problem.SHORT;
        }
        else if (ground.isBlocked(line))
        {
            problem = Problem.GROUND;
        }
        else if (line.size() > 2 && !type.getFamily().isTurn(LiftLine.getTurn(line)))
        {
            problem = Problem.TURN;
        }
        else if (section > type.getFigures().maxLength())
        {
            problem = type.getFamily().hasMidStation() ? Problem.SECTION : Problem.LONG;
        }
        else if (slope < (type == LiftType.CARPET ? 0.03 : 0.05))
        {
            problem = Problem.FLAT;
        }
        else
        {
            problem = getWayProblem(line, type, slope);
        }
        return problem;
    }

    /**
     * Get what forbids the way of a lift between its stations.
     * 
     * @param line Its points, from the bottom to the top.
     * @param type Its type.
     * @param slope Its slope, its rise for a distance of 1.
     * @return The problem.
     */
    private Problem getWayProblem(List<GroundPoint> line, LiftType type, double slope)
    {
        final double maxSlope = type.getFigures().maxSlope();
        final Problem problem;
        if (slope > maxSlope)
        {
            problem = Problem.STEEP;
        }
        else if (type.getFamily().isOnGround())
        {
            problem = ground.isSnowWay(line, maxSlope) ? Problem.NONE : Problem.SNOW_WAY;
        }
        else
        {
            problem = ground.isUnderCable(line) ? Problem.NONE : Problem.CABLE;
        }
        return problem;
    }

    /**
     * Tell whether two points of a lift are too near.
     * 
     * @param line Its points.
     * @param limit The distance to keep between them, in meters.
     * @return <code>true</code> if they are.
     */
    private static boolean isShort(List<GroundPoint> line, double limit)
    {
        for (int i = 1; i < line.size(); i++)
        {
            if (line.get(i - 1).getDistance(line.get(i)) < limit)
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Check if stations are on this ground.
     * 
     * @param stations The stations.
     * @return <code>true</code> if the ground is at their altitude.
     */
    boolean isGround(List<Station> stations)
    {
        return stations.stream()
                       .allMatch(station -> Math.abs(ground.getAltitude(station.getPoint()) - station.altitude()) < 5);
    }
}
