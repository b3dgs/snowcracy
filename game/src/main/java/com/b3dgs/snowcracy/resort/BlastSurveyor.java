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
import java.util.List;

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * Measures the blasting lines: where the cable can go, and where its charges set off an avalanche.
 */
final class BlastSurveyor
{
    /** The shortest part between two places, in meters. */
    private static final double SHORTEST = 100;
    /** The longest cable, in meters. */
    private static final double LONGEST = 2500;
    /** The distance between two places read under the cable, in meters. */
    private static final double STEP = 20;
    /** The least distance between two charges, in meters. */
    private static final double APART = 140;

    /** The ground. */
    private final Survey survey;
    /** The ground under a cable. */
    private final LiftGround ground;

    /**
     * Create the surveyor.
     * 
     * @param survey The ground.
     */
    BlastSurveyor(Survey survey)
    {
        super();
        this.survey = survey;
        ground = new LiftGround(survey);
    }

    /**
     * Measure a line.
     * 
     * @param points The places where the cable turns or ends, two at least.
     * @param resort The resort.
     * @return The line, and why it cannot be planned.
     */
    BlastDraft measure(List<GroundPoint> points, Resort resort)
    {
        final List<Station> stations = new ArrayList<>();
        points.forEach(point -> stations.add(ground.createStation(point)));
        double length = 0;
        double shortest = Double.MAX_VALUE;
        for (int i = 1; i < points.size(); i++)
        {
            final double leg = points.get(i - 1).getDistance(points.get(i));
            shortest = Math.min(shortest, leg);
            length += Maths.length(leg, stations.get(i).altitude() - stations.get(i - 1).altitude());
        }
        final BlastLine line = new BlastLine(stations, findDrops(points), length);
        return new BlastDraft(line, getProblem(points, line, shortest, resort));
    }

    /**
     * Get why a line cannot be planned.
     * 
     * @param points The places where the cable turns or ends.
     * @param line The line.
     * @param shortest The shortest distance between two places, in meters.
     * @param resort The resort.
     * @return The problem.
     */
    private Problem getProblem(List<GroundPoint> points, BlastLine line, double shortest, Resort resort)
    {
        final Problem problem;
        if (shortest < SHORTEST)
        {
            problem = Problem.SHORT;
        }
        else if (line.length() > LONGEST)
        {
            problem = Problem.LONG_CABLE;
        }
        else if (!ground.isUnderCable(points))
        {
            problem = Problem.CABLE;
        }
        else if (resort.lifts().stream().anyMatch(lift -> LiftLine.isCrossing(points, resort.getLine(lift))))
        {
            problem = Problem.CROSSING;
        }
        else
        {
            problem = line.drops().isEmpty() ? Problem.NO_SLOPE : Problem.NONE;
        }
        return problem;
    }

    /**
     * Find where to drop the charges: where the ground under the cable is steep enough, and away from each other.
     * 
     * @param points The places where the cable turns or ends.
     * @return The places.
     */
    private List<Station> findDrops(List<GroundPoint> points)
    {
        final List<Station> drops = new ArrayList<>();
        for (int i = 1; i < points.size(); i++)
        {
            final int steps = Math.max(1, (int) (points.get(i - 1).getDistance(points.get(i)) / STEP));
            for (int j = 0; j <= steps; j++)
            {
                final GroundPoint place = points.get(i - 1).mix(points.get(i), (double) j / steps);
                final boolean steep = survey.getTerrain().getSlope(place.x(), place.y()) >= BlastCover.STEEP;
                if (steep && drops.stream().noneMatch(drop -> drop.getPoint().getDistance(place) < APART))
                {
                    drops.add(ground.createStation(place));
                }
            }
        }
        return drops;
    }
}
