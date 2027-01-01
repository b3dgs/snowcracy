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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.snowcracy.numeric.Pause;

/**
 * Finds the way down of the runs the player draws, from a point to the next one, on the real slopes. Each part depends
 * on its two points only: what is placed stays where it is, wherever the run goes on.
 */
final class RunSurveyor
{
    // CHECKSTYLE OFF: MagicNumber (limits of a run, each read once beside what it limits)

    /** How much a part may go up, in meters: a run may cross a dip. */
    private static final double CLIMB = 9;

    /** The ground. */
    private final Survey survey;
    /** Finds the ways. */
    private final RouteFinder finder = new RouteFinder(Pause.NONE);
    /** Rounds them. */
    private final RunShaper shaper;
    /** The parts of the last run found, not to find again those that stay. */
    private Map<Part, RunLine> known = Map.of();
    /** The resort of these parts. */
    private Resort seen;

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
        final int count = points.size() - 1;
        final double start = survey.getAltitude(points.get(0).toCell());
        final double last = survey.getAltitude(points.get(count - 1).toCell());
        final double end = survey.getAltitude(points.get(count).toCell());
        final Problem problem;
        if (straight < 150)
        {
            problem = Problem.SHORT;
        }
        else
        {
            problem = end > Math.min(start - 10, last + CLIMB) ? Problem.UPHILL : Problem.NONE;
        }
        final List<GroundPoint> placed = problem == Problem.NONE ? points : points.subList(0, count);
        final List<RunLine> parts = findParts(placed, wished, resort);
        final RunDraft draft;
        if (parts.size() == count)
        {
            draft = RunDraft.create(join(parts), wished, Problem.NONE);
        }
        else
        {
            draft = RunDraft.refuse(problem == Problem.NONE ? Problem.NO_WAY : problem, join(parts), wished);
        }
        return draft;
    }

    /**
     * Join parts.
     * 
     * @param parts The parts.
     * @return Their line, <code>null</code> if there are none.
     */
    private RunLine join(List<RunLine> parts)
    {
        return parts.isEmpty() ? null : RunLine.join(parts, survey.getTerrain());
    }

    /**
     * Find the parts of a run, up to the first one without a way.
     * 
     * @param points The points it goes through.
     * @param wished The level asked, <code>null</code> for the gentlest.
     * @param resort The resort.
     * @return The parts found.
     */
    private List<RunLine> findParts(List<GroundPoint> points, Grade wished, Resort resort)
    {
        final Map<Part, RunLine> before = resort.equals(seen) ? known : Map.of();
        final Network use = createUse(resort);
        final List<RunLine> lines = new ArrayList<>();
        known = new HashMap<>();
        seen = resort;
        for (int i = 1; i < points.size(); i++)
        {
            final Part part = new Part(points.get(i - 1), points.get(i), wished);
            final RunLine line = before.containsKey(part) ? before.get(part) : findLine(part, use);
            known.put(part, line);
            if (line == null)
            {
                break;
            }
            lines.add(line);
        }
        return lines;
    }

    /**
     * Find the line of a part.
     * 
     * @param part The part.
     * @param use The ground the other runs use.
     * @return The line, <code>null</code> when there is none.
     */
    private RunLine findLine(Part part, Network use)
    {
        final double straight = part.from.getDistance(part.to);
        RunLine shortest = null;
        for (final RunLevel level : RunLevel.values())
        {
            if (level.getGrade() == part.wished || part.wished == null && level != RunLevel.ROUTE)
            {
                final RunLine line = findLine(part, level, use);
                if (line != null && line.length() <= straight * 1.6 + Math.min(250, straight))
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
     * Find the line of a part for a level.
     * 
     * @param part The part.
     * @param level The level.
     * @param use The ground the other runs use.
     * @return The line, <code>null</code> when there is none.
     */
    private RunLine findLine(Part part, RunLevel level, Network use)
    {
        final int from = part.from.toCell();
        final int to = part.to.toCell();
        final int[] cells = from == to ? new int[]
        {
            from
        } : finder.find(from, to, new RunRule(survey, use, level, 0));
        return cells.length == 0 ? null
                                 : shaper.round(cells,
                                                part.from.toPlace(),
                                                part.to.toPlace(),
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

    /**
     * A part of a run between two points.
     * 
     * @param from The first point.
     * @param to The last point.
     * @param wished The level asked, <code>null</code> for the gentlest.
     */
    private record Part(GroundPoint from, GroundPoint to, Grade wished)
    {
        // Values only.
    }
}
