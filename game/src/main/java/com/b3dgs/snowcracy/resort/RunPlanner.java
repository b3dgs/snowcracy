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

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Opens runs between the stations. Where a way down follows older runs nothing is built: only its new parts become
 * runs, which leave or meet the older ones on their way.
 */
final class RunPlanner
{
    // CHECKSTYLE OFF: MagicNumber (limits of a run, each read once beside what it limits)

    /** No fair way between two stations. */
    static final int NO_WAY = -1;
    /** The most new parts of a way. */
    private static final int MAX_PARTS = 2;
    /** Strengths tried to round a run, the smoothest first. */
    private static final int[] ROUNDINGS =
    {
        130, 60, 34, 18, 9, 4
    };

    /** The ground. */
    private final Survey survey;
    /** The plan. */
    private final Network network;
    /** Finds the ways. */
    private final RouteFinder finder;
    /** The ways without a fair run. */
    private final Set<Way> failed = new LinkedHashSet<>();
    /** Whether runs may turn more: on the roughest ground a young resort has them rather than none. */
    private boolean winding;

    /**
     * Create the planner.
     * 
     * @param survey The ground.
     * @param network The plan.
     * @param finder Finds the ways.
     */
    RunPlanner(Survey survey, Network network, RouteFinder finder)
    {
        super();
        this.survey = survey;
        this.network = network;
        this.finder = finder;
    }

    /**
     * Set whether runs may turn more.
     * 
     * @param winding <code>true</code> if they may.
     */
    void setWinding(boolean winding)
    {
        this.winding = winding;
    }

    /**
     * Open a way down between two stations.
     * 
     * @param from The cell of the top.
     * @param to The cell of the bottom.
     * @param level The level.
     * @return The number of runs built, 0 if the older ones already lead there, {@link #NO_WAY} without a fair way.
     */
    int open(int from, int to, RunLevel level)
    {
        final Way way = new Way(from, to, level);
        return isWorth(way) && !failed.contains(way) ? open(way) : NO_WAY;
    }

    /**
     * Open a way down.
     * 
     * @param way The way.
     * @return The number of runs built, 0 if the older ones already lead there, {@link #NO_WAY} without a fair way.
     */
    private int open(Way way)
    {
        final int variety = (int) ((network.getRuns().size() * 13.7 + 5) * 7.3) % Survey.VARIETIES;
        final int[] cells = finder.find(way.from, way.to, new RunRule(survey, network, way.level, variety));
        if (cells.length == 0)
        {
            failed.add(way);
            return NO_WAY;
        }
        final Network.Mark mark = network.mark();
        final int built = build(way, cells);
        if (built == NO_WAY)
        {
            network.undo(mark);
        }
        else
        {
            network.claim(mark.runs());
        }
        return built;
    }

    /**
     * Tell whether a way may give a run of its level, before looking for it.
     * 
     * @param way The way.
     * @return <code>true</code> if it may.
     */
    private boolean isWorth(Way way)
    {
        final double drop = survey.getAltitude(way.from) - survey.getAltitude(way.to);
        final double shortest = drop / way.level.getSlopes().steepest();
        final double longest = Survey.getDistance(way.from, way.to) * (way.level == RunLevel.GREEN ? 2.6 : 2) + 200;
        return drop >= 40 && shortest <= longest && (way.level != RunLevel.BLACK || isBlackMissing());
    }

    /**
     * Tell whether there are few black runs.
     * 
     * @return <code>true</code> if one more is welcome.
     */
    private boolean isBlackMissing()
    {
        final long black = network.getRuns().stream().filter(run -> run.line().steepest() > 0.4).count();
        return black < Math.max(1, 0.13 * (network.getRuns().size() + 1));
    }

    /**
     * Build the new parts of a way.
     * 
     * @param way The way.
     * @param cells Its cells.
     * @return The number of runs built, {@link #NO_WAY} if one is not fair.
     */
    private int build(Way way, int[] cells)
    {
        int built = 0;
        int first = skip(cells, 0, way.level, true);
        while (first < cells.length - 1)
        {
            final int last = skip(cells, first, way.level, false);
            if (built >= MAX_PARTS || !build(way, cells, first, last))
            {
                return NO_WAY;
            }
            built++;
            first = skip(cells, last, way.level, true);
        }
        return built;
    }

    /**
     * Follow a way while it is on older runs, or while it is not.
     * 
     * @param cells The cells of the way.
     * @param first The index of the first cell.
     * @param level The level.
     * @param old <code>true</code> to follow the older runs.
     * @return The index of the cell where this ends.
     */
    private int skip(int[] cells, int first, RunLevel level, boolean old)
    {
        int index = first;
        while (index < cells.length - 1 && network.getNext(cells[index], level) == cells[index + 1] == old)
        {
            index++;
        }
        return index;
    }

    /**
     * Build a new part of a way.
     * 
     * @param way The way.
     * @param cells Its cells.
     * @param first The index of the first cell of the part.
     * @param last The index of its last cell.
     * @return <code>true</code> if it gives a fair run.
     */
    private boolean build(Way way, int[] cells, int first, int last)
    {
        final int startRun = first == 0 ? RunEnd.NONE : network.getOwner(cells[first - 1]);
        final int endRun = last == cells.length - 1 ? RunEnd.NONE : network.getOwner(cells[last]);
        final int startPoint = getPoint(startRun, cells[first], 0);
        // It meets the other run a little lower, at a slant.
        final int endPoint = getPoint(endRun, cells[last], 4);
        final int[] part = Arrays.copyOfRange(cells, first, last + 1);
        final RunLine line = round(part,
                                   getPlace(startRun, startPoint, cells[first]),
                                   getPlace(endRun, endPoint, cells[last]),
                                   way.level);
        boolean built = false;
        if (line != null && isFair(line, way.level))
        {
            final RunPlan.End start = createEnd(startRun, startPoint, way.from);
            final RunPlan.End end = createEnd(endRun, endPoint, way.to);
            built = !isCrowded(start.node(), end.node());
            if (built)
            {
                final List<Integer> covered = List.of(Arrays.stream(part).boxed().toArray(Integer[]::new));
                network.getRuns().add(new RunPlan(way.level, start, end, line, covered));
            }
        }
        return built;
    }

    /**
     * Get the point of a run near a cell.
     * 
     * @param run The index of the run, {@link RunEnd#NONE} without one.
     * @param cell The cell.
     * @param after The number of points after the nearest one.
     * @return The index of the point, 0 without a run.
     */
    private int getPoint(int run, int cell, int after)
    {
        if (run == RunEnd.NONE)
        {
            return 0;
        }
        final RunLine line = network.getRuns().get(run).line();
        return Math.min(line.points().size() - 1, line.getNearest(Survey.getPlace(cell)) + after);
    }

    /**
     * Get the place where a run starts or ends.
     * 
     * @param run The index of the run it leaves or meets, {@link RunEnd#NONE} at a station.
     * @param point The index of the point on this run.
     * @param cell The cell of the station.
     * @return The place.
     */
    private Place getPlace(int run, int point, int cell)
    {
        return run == RunEnd.NONE ? Survey.getPlace(cell) : network.getRuns().get(run).line().points().get(point);
    }

    /**
     * Create the end of a run.
     * 
     * @param run The index of the run it leaves or meets, {@link RunEnd#NONE} at a station.
     * @param point The index of the point on this run.
     * @param station The cell of the station.
     * @return The end.
     */
    private RunPlan.End createEnd(int run, int point, int station)
    {
        final int node = run == RunEnd.NONE ? station : network.getNode(run, point);
        return new RunPlan.End(node, node < Survey.COUNT ? RunEnd.NONE : run);
    }

    /**
     * Round a run as much as the ground allows.
     * 
     * @param cells The cells.
     * @param from The first point.
     * @param to The last point.
     * @param level The level.
     * @return The line, <code>null</code> when none keeps to the level.
     */
    private RunLine round(int[] cells, Place from, Place to, RunLevel level)
    {
        for (final int strength : ROUNDINGS)
        {
            final RunLine line = RunLine.create(cells, from, to, strength, survey.getTerrain());
            final boolean flowing = line.climb() <= (winding ? 9 : 6);
            if (flowing && line.steepest() * 100 <= level.getGrade().getSteepest()
                && isOnGround(line, level) && isCalm(line, level))
            {
                return line;
            }
        }
        return null;
    }

    /**
     * Tell whether a line stays on the ground a run may use, and is seen on the map.
     * 
     * @param line The line.
     * @param level The level.
     * @return <code>true</code> if it does.
     */
    private boolean isOnGround(RunLine line, RunLevel level)
    {
        final int count = line.points().size();
        final double steepest = level.getSlopes().ground() + 0.1;
        int hidden = 0;
        for (int i = 0; i < count; i++)
        {
            final Place point = line.points().get(i);
            final int cell = Survey.getCell(point.u(), point.v());
            final boolean onWay = i > 3 && i < count - 4;
            if (onWay && survey.isBlocked(cell) || survey.getSlope(cell) > steepest)
            {
                return false;
            }
            hidden += survey.isVisible(cell) ? 0 : 1;
        }
        return hidden <= count * 0.12;
    }

    /**
     * Tell whether a line does not turn left and right more than a groomed run does.
     * 
     * @param line The line.
     * @param level The level.
     * @return <code>true</code> if it does not.
     */
    private boolean isCalm(RunLine line, RunLevel level)
    {
        return line.getTurns() < (winding ? 1.9 : 1) * (1.2 + line.length() / 1000 * level.getTurns());
    }

    /**
     * Tell whether a run is worth being built: long enough, without a long detour, and not beside another one.
     * 
     * @param line The line.
     * @param level The level.
     * @return <code>true</code> if it is.
     */
    private boolean isFair(RunLine line, RunLevel level)
    {
        final List<Place> points = line.points();
        final double straight = points.get(0).getDistance(points.get(points.size() - 1));
        final long beside = points.stream()
                                  .filter(point -> network.getUse(Survey.getCell(point.u(), point.v())) > 0.3)
                                  .count();
        return line.length() >= 280 && line.drop() >= 25 && line.length() <= straight * level.getDetour() + 250
               && beside <= points.size() * 0.4;
    }

    /**
     * Tell whether too many runs start or end at the ends of a new one.
     * 
     * @param start The node of its top.
     * @param end The node of its bottom.
     * @return <code>true</code> if there is no room for it.
     */
    private boolean isCrowded(int start, int end)
    {
        final long out = network.getRuns().stream().filter(run -> run.start().node() == start).count();
        final long in = network.getRuns().stream().filter(run -> run.end().node() == end).count();
        final int most = end == network.getTown() ? 4 : 3;
        final boolean crowded = start < Survey.COUNT && out >= 3 || end < Survey.COUNT && in >= most;
        return crowded || start == end;
    }

    /**
     * A way down of a level between two stations.
     * 
     * @param from The cell of the top.
     * @param to The cell of the bottom.
     * @param level The level.
     */
    private record Way(int from, int to, RunLevel level)
    {
        // Values only.
    }
}
