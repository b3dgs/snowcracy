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
package com.b3dgs.snowcracy.snowpark;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * The part of a run where a park is.
 * 
 * @param run The index of the run.
 * @param path The line of the run.
 * @param middle The index of the point of this line the park is around.
 */
public record ParkSite(int run, Path path, int middle)
{
    /** The distance between the park and the run it is on, in meters. */
    private static final double REACH = 40;
    /** The points of its line. */
    private static final int POINTS = 8;
    /** The whole of a percentage. */
    private static final double PERCENT = 100;

    /**
     * Find the run under a place. A snowpark is shaped by the groomers: ski routes have none.
     * 
     * @param resort The resort.
     * @param place The place, <code>null</code> for none.
     * @return The part of the run around it, <code>null</code> if there is no run there.
     */
    public static ParkSite find(Resort resort, GroundPoint place)
    {
        ParkSite found = null;
        double best = REACH;
        for (int i = 0; i < resort.runs().size() && place != null; i++)
        {
            final Run run = resort.runs().get(i);
            final int nearest = run.path().getNearest(place);
            final double distance = run.path().getPoint(nearest).getDistance(place);
            if (distance < best && !run.grade().isRoute())
            {
                best = distance;
                found = new ParkSite(i, run.path(), nearest);
            }
        }
        return found;
    }

    /**
     * Get the place the park is around.
     * 
     * @return The place, from which {@link #find(Resort, GroundPoint)} gives the same site.
     */
    public GroundPoint getPlace()
    {
        return path.getPoint(middle);
    }

    /**
     * Get where the park starts.
     * 
     * @return The distance from the top of the run, in meters.
     */
    private double getStart()
    {
        final double most = Math.max(0, path.getLength() - ParkPlan.LENGTH);
        return Maths.clamp(path.getDistance(middle) - ParkPlan.LENGTH / 2, 0, most);
    }

    /**
     * Get the line of the park.
     * 
     * @return Its points, from the top.
     */
    public List<GroundPoint> getLine()
    {
        final double start = getStart();
        final List<GroundPoint> line = new ArrayList<>();
        for (int i = 0; i <= POINTS; i++)
        {
            line.add(path.getSide(start + ParkPlan.LENGTH * i / POINTS, 0));
        }
        return line;
    }

    /**
     * Get the slope of the park.
     * 
     * @param terrain The ground.
     * @return The slope, in percent.
     */
    public double getSlope(Terrain terrain)
    {
        final double start = getStart();
        final double drop = getAltitude(terrain, path.getSide(start, 0))
                            - getAltitude(terrain, path.getSide(start + ParkPlan.LENGTH, 0));
        return PERCENT * drop / ParkPlan.LENGTH;
    }

    /**
     * Get the altitude of the middle of the park.
     * 
     * @param terrain The ground.
     * @return The altitude, in meters.
     */
    public double getAltitude(Terrain terrain)
    {
        return getAltitude(terrain, getPlace());
    }

    /**
     * Get the altitude of a point.
     * 
     * @param terrain The ground.
     * @param point The point.
     * @return The altitude, in meters.
     */
    private static double getAltitude(Terrain terrain, GroundPoint point)
    {
        return terrain.getAltitude(point.x() / Terrain.SIZE, point.y() / Terrain.SIZE);
    }

    /**
     * Tell why no park can be here.
     * 
     * @param terrain The ground.
     * @param rules What a park needs.
     * @return The problem.
     */
    ParkProblem check(Terrain terrain, ParkRules rules)
    {
        final ParkProblem problem;
        if (path.getLength() < ParkPlan.LENGTH)
        {
            problem = ParkProblem.SHORT;
        }
        else
        {
            final double slope = getSlope(terrain);
            final ParkProblem steep = slope > rules.steepest() ? ParkProblem.STEEP : ParkProblem.NONE;
            problem = slope < rules.gentlest() ? ParkProblem.FLAT : steep;
        }
        return problem;
    }
}
