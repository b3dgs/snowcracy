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
import java.util.Comparator;
import java.util.List;

/**
 * Marks ski routes in a resort made by the game: down the steep and wide ground the runs leave free, from the top of
 * a lift to a station or to a run. A mountain without such ground has none.
 */
final class SkiRoutePlanner
{
    // CHECKSTYLE OFF: MagicNumber (limits of a route, each read once beside what it limits)

    /** The most ways looked for from a lift to mark one route. */
    private static final int TRIES = 3;
    /** The best line first. */
    private static final Comparator<Line> BEST = Comparator.comparingDouble(Line::score).reversed();
    /** The least drop of a route, in meters. */
    private static final double DROP = 250;
    /** The distance between two places where a route may meet a run, in meters. */
    private static final double STEP = 300;
    /** The places looked at along a straight line. */
    private static final int SAMPLES = 24;

    /** The ground. */
    private final Survey survey;
    /** Finds the ways. */
    private final RunSurveyor surveyor;
    /** Gives the names. */
    private final Names names;

    /**
     * Create the planner.
     * 
     * @param survey The ground.
     * @param names Gives the names.
     */
    SkiRoutePlanner(Survey survey, Names names)
    {
        super();
        this.survey = survey;
        surveyor = new RunSurveyor(survey, survey.getTerrain().getPause());
        this.names = names;
    }

    /**
     * Mark the routes.
     * 
     * @param resort The resort.
     * @param most The most routes.
     * @return The resort with its routes, the same one without a place for any.
     */
    Resort plan(Resort resort, int most)
    {
        Resort marked = resort;
        for (int i = 0; i < most; i++)
        {
            final RunDraft draft = find(marked);
            if (draft == null)
            {
                break;
            }
            final ResortBuilder builder = new ResortBuilder(marked);
            builder.addRun(names.drawRun(), draft);
            marked = builder.build();
        }
        return marked;
    }

    /**
     * Find the best place for one more route.
     * 
     * @param resort The resort.
     * @return The route, <code>null</code> without a place.
     */
    private RunDraft find(Resort resort)
    {
        final Network use = Network.createUse(resort);
        final List<GroundPoint> bottoms = getBottoms(resort);
        final List<Line> lines = new ArrayList<>();
        for (final Lift lift : resort.lifts())
        {
            final boolean marked = resort.runs()
                                         .stream()
                                         .anyMatch(run -> run.grade().isRoute() && run.start().station() == lift.to());
            final GroundPoint top = resort.stations().get(lift.to()).getPoint();
            final List<Line> down = marked ? List.of() : getLines(top, bottoms, use);
            lines.addAll(down.subList(0, Math.min(TRIES, down.size())));
        }
        lines.sort(BEST);
        for (final Line line : lines)
        {
            final RunDraft draft = surveyor.find(List.of(line.top, line.bottom), Grade.ROUTE, resort);
            if (draft.problem() == Problem.NONE && isFair(line, draft, use))
            {
                return draft;
            }
        }
        return null;
    }

    /**
     * Get the straight lines down from the top of a lift over ground that suits a route.
     * 
     * @param top The top.
     * @param bottoms The places where a route may end.
     * @param use The ground the runs use.
     * @return The lines, the best first.
     */
    private List<Line> getLines(GroundPoint top, List<GroundPoint> bottoms, Network use)
    {
        final List<Line> lines = new ArrayList<>();
        for (final GroundPoint bottom : bottoms)
        {
            final double drop = survey.getAltitude(top.toCell()) - survey.getAltitude(bottom.toCell());
            final double slope = drop / Math.max(1, top.getDistance(bottom));
            final double free = getFree(top, bottom, use);
            if (drop >= DROP && slope > 0.25 && slope < 0.75 && free > 0.5)
            {
                lines.add(new Line(top, bottom, slope + 1.5 * free));
            }
        }
        lines.sort(BEST);
        return lines;
    }

    /**
     * Get the places where a route may end.
     * 
     * @param resort The resort.
     * @return The places: the stations and points of the runs.
     */
    private static List<GroundPoint> getBottoms(Resort resort)
    {
        final List<GroundPoint> bottoms = new ArrayList<>();
        resort.stations().forEach(station -> bottoms.add(station.getPoint()));
        for (final Run run : resort.runs())
        {
            GroundPoint last = run.path().getPoint(0);
            for (int i = 1; i < run.path().size() - 1; i++)
            {
                final GroundPoint point = run.path().getPoint(i);
                if (point.getDistance(last) >= STEP)
                {
                    bottoms.add(point);
                    last = point;
                }
            }
        }
        return bottoms;
    }

    /**
     * Get how much of a straight line no run uses.
     * 
     * @param top Its top.
     * @param bottom Its bottom.
     * @param use The ground the runs use.
     * @return The share, from 0 to 1.
     */
    private static double getFree(GroundPoint top, GroundPoint bottom, Network use)
    {
        int free = 0;
        for (int i = 0; i < SAMPLES; i++)
        {
            free += use.getUse(top.mix(bottom, (i + 0.5) / SAMPLES).toCell()) > 0 ? 0 : 1;
        }
        return free / (double) SAMPLES;
    }

    /**
     * Tell whether a route is worth being marked: steep, without a detour, seen on the map and away from the runs.
     * 
     * @param line The line it was looked for on.
     * @param draft The route.
     * @param use The ground the runs use.
     * @return <code>true</code> if it is.
     */
    private boolean isFair(Line line, RunDraft draft, Network use)
    {
        final Path path = draft.path();
        int free = 0;
        int seen = 0;
        for (int i = 0; i < path.size(); i++)
        {
            final int cell = path.getPoint(i).toCell();
            free += use.getUse(cell) > 0 ? 0 : 1;
            seen += survey.isVisible(cell) ? 1 : 0;
        }
        final RunProfile profile = draft.profile();
        final boolean steep = profile.averageSlope() > 24 && profile.steepestSlope() > Grade.RED.getSteepest();
        final boolean alone = free > 0.6 * path.size() && seen > 0.8 * path.size();
        return steep && alone && profile.length() < line.top.getDistance(line.bottom) * 1.5;
    }

    /**
     * A straight line from the top of a lift to a place where a route may end.
     * 
     * @param top The top.
     * @param bottom The bottom.
     * @param score How good it is for a route.
     */
    private record Line(GroundPoint top, GroundPoint bottom, double score)
    {
        // Values only.
    }
}
