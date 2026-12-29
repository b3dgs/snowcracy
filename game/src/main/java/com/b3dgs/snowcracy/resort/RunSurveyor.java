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

import com.b3dgs.snowcracy.numeric.Pause;

/**
 * Finds the way down of the runs the player draws, from a point to the next one, on the real slopes.
 */
final class RunSurveyor
{
    // CHECKSTYLE OFF: MagicNumber (limits of a run, each read once beside what it limits)

    /** The ground. */
    private final Survey survey;
    /** Finds the ways. */
    private final RouteFinder finder = new RouteFinder(Pause.NONE);
    /** Rounds them. */
    private final RunShaper shaper;

    /**
     * Create the surveyor.
     * 
     * @param survey The ground.
     */
    RunSurveyor(Survey survey)
    {
        super();
        this.survey = survey;
        shaper = new RunShaper(survey);
    }

    /**
     * Find a run.
     * 
     * @param points Its top, the points it goes through and its bottom.
     * @param wished The level asked, <code>null</code> for the gentlest the ground allows without a long detour.
     * @param resort The resort: the run stays away from the other ones on its way.
     * @return The run.
     */
    RunDraft find(List<GroundPoint> points, Grade wished, Resort resort)
    {
        double straight = 0;
        for (int i = 1; i < points.size(); i++)
        {
            straight += points.get(i - 1).getDistance(points.get(i));
        }
        final int start = points.get(0).toCell();
        final int end = points.get(points.size() - 1).toCell();
        final RunDraft draft;
        if (straight < 150 || start == end)
        {
            draft = RunDraft.refuse(Problem.SHORT);
        }
        else if (survey.getAltitude(end) > survey.getAltitude(start) - 10)
        {
            draft = RunDraft.refuse(Problem.UPHILL);
        }
        else
        {
            draft = create(findLine(points, wished, straight, createUse(resort)), wished);
        }
        return draft;
    }

    /**
     * Create a run from its line.
     * 
     * @param line The line, <code>null</code> if there is none.
     * @param wished The level asked, <code>null</code> for the suggested one.
     * @return The run.
     */
    private static RunDraft create(RunLine line, Grade wished)
    {
        if (line == null)
        {
            return RunDraft.refuse(Problem.NO_WAY);
        }
        final RunProfile profile = line.createProfile();
        return new RunDraft(wished == null ? profile.getSuggestedGrade() : wished,
                            new Path(line.points()),
                            profile,
                            Problem.NONE);
    }

    /**
     * Find the line of a run.
     * 
     * @param points The points it goes through.
     * @param wished The level asked, <code>null</code> for the gentlest.
     * @param straight The distance along the points, in meters.
     * @param use The ground the other runs use.
     * @return The line, <code>null</code> when there is none.
     */
    private RunLine findLine(List<GroundPoint> points, Grade wished, double straight, Network use)
    {
        RunLine shortest = null;
        for (final RunLevel level : RunLevel.values())
        {
            if (wished == null || level.getGrade() == wished)
            {
                final RunLine line = findLine(points, level, use);
                if (line != null && line.length() <= straight * 1.6 + 250)
                {
                    return line;
                }
                if (line != null && (shortest == null || line.length() < shortest.length()))
                {
                    shortest = line;
                }
            }
        }
        return shortest;
    }

    /**
     * Find the line of a run of a level.
     * 
     * @param points The points it goes through.
     * @param level The level.
     * @param use The ground the other runs use.
     * @return The line, <code>null</code> when there is none.
     */
    private RunLine findLine(List<GroundPoint> points, RunLevel level, Network use)
    {
        final RunRule rule = new RunRule(survey, use, level, 0);
        final List<Integer> cells = new ArrayList<>();
        for (int i = 1; i < points.size(); i++)
        {
            final int from = points.get(i - 1).toCell();
            final int to = points.get(i).toCell();
            final int[] part = from == to ? new int[]
            {
                from
            } : finder.find(from, to, rule);
            if (part.length == 0)
            {
                return null;
            }
            for (int j = cells.isEmpty() ? 0 : 1; j < part.length; j++)
            {
                cells.add(Integer.valueOf(part[j]));
            }
        }
        return shaper.round(cells.stream().mapToInt(Integer::intValue).toArray(),
                            points.get(0).toPlace(),
                            points.get(points.size() - 1).toPlace(),
                            level,
                            RunShaper.Tolerance.DRAWN);
    }

    /**
     * Mark the ground the runs use.
     * 
     * @param resort The resort.
     * @return The plan that knows it.
     */
    private static Network createUse(Resort resort)
    {
        final Network network = new Network(resort.stations().get(0).getPoint().toCell());
        for (final Run run : resort.runs())
        {
            for (int i = 0; i < run.path().size(); i++)
            {
                network.use(run.path().getPoint(i).toCell());
            }
        }
        return network;
    }
}
