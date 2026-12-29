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

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntPredicate;
import java.util.stream.Stream;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.resort.Network.LiftPlan;

/**
 * Builds the lifts one by one, each with its way back: a lift without a fair run down is not built.
 */
final class LiftPlanner
{
    // CHECKSTYLE OFF: MagicNumber (limits of the search, each read once beside what it limits)

    /** The most lifts tried. */
    private static final int TRIES = 120;
    /** The places compared for a lift. */
    private static final int CHOICES = 300;

    /** The ground. */
    private final Survey survey;
    /** The plan. */
    private final Network network;
    /** Opens the runs. */
    private final RunPlanner runs;
    /** The generator of the resort. */
    private final RandomSource random;
    /** Tells where a lift can be built. */
    private final LiftRules rules;
    /** The lifts without a way back. */
    private final Set<LiftPlan> failed = new LinkedHashSet<>();

    /**
     * Create the planner.
     * 
     * @param survey The ground.
     * @param network The plan.
     * @param runs Opens the runs.
     * @param random The generator of the resort.
     */
    LiftPlanner(Survey survey, Network network, RunPlanner runs, RandomSource random)
    {
        super();
        this.survey = survey;
        this.network = network;
        this.runs = runs;
        this.random = random;
        rules = new LiftRules(survey, network);
    }

    /**
     * Build the lifts.
     */
    void plan()
    {
        final LiftSites sites = LiftSites.find(survey, random);
        if (!sites.tops().isEmpty())
        {
            build(sites);
            runs.setWinding(false);
        }
    }

    /**
     * Build the lifts on their sites. After some tries, winding runs are taken where there are few lifts.
     * 
     * @param sites The sites.
     */
    private void build(LiftSites sites)
    {
        final int goal = 9 + random.nextInt(6);
        final int fromTown = survey.getTerrain().getSettings().liftAccess() > 0.66 ? 1 : 2;
        for (int tries = 0; tries < TRIES && network.getLifts().size() < goal; tries++)
        {
            final int count = network.getLifts().size();
            relax(tries, count);
            final boolean known = tries < 10 || random.nextDouble() < 0.45;
            final LiftPlan lift = choose(known ? network.getStations() : sites.bottoms(),
                                         sites.tops(),
                                         known && count < fromTown && tries < 14);
            if (lift != null && !build(lift))
            {
                failed.add(lift);
            }
        }
    }

    /**
     * Take winding runs where there are few lifts, and try again the lifts that failed before.
     * 
     * @param tries The number of tries done.
     * @param count The number of lifts.
     */
    private void relax(int tries, int count)
    {
        runs.setWinding(tries > 16 && count < 2 || tries > 50 && count < 5);
        if (tries == 17 || tries == 51)
        {
            failed.clear();
        }
    }

    /**
     * Build the corner of the beginners: a short lift and a green run beside the town.
     */
    void planBeginners()
    {
        final int town = network.getTown();
        int top = RouteFinder.NONE;
        double best = Double.MAX_VALUE;
        for (int cell = 0; cell < Survey.COUNT; cell++)
        {
            final double score = getBeginnerScore(cell);
            if (score < best && rules.isFree(new LiftPlan(town, cell)))
            {
                best = score;
                top = cell;
            }
        }
        final Network.Mark mark = network.mark();
        if (top != RouteFinder.NONE && runs.open(top, town, RunLevel.GREEN) != RunPlanner.NO_WAY)
        {
            finish(new LiftPlan(town, top), mark);
        }
    }

    /**
     * Get how far a cell is from the best top of the lift of the beginners.
     * 
     * @param cell The cell.
     * @return The score, the lowest is the best one, {@link Double#MAX_VALUE} when no lift may end there.
     */
    private double getBeginnerScore(int cell)
    {
        final double rise = survey.getAltitude(cell) - survey.getAltitude(network.getTown());
        final double distance = Survey.getDistance(cell, network.getTown());
        final double slope = rise / Math.max(1, distance);
        final boolean fair = survey.isUsable(cell) && Math.abs(rise - 65) < 35 && Math.abs(distance - 500) < 200;
        return fair && slope < 0.14 && slope > 0.07 ? Math.abs(distance - 480) + network.getUse(cell) * 200
                                                    : Double.MAX_VALUE;
    }

    /**
     * Choose the best of some places drawn for a lift.
     * 
     * @param bottoms The cells for its bottom station.
     * @param tops The cells for its top station.
     * @param fromTown <code>true</code> to start from the town.
     * @return The lift, <code>null</code> if none can be built.
     */
    private LiftPlan choose(List<Integer> bottoms, List<Integer> tops, boolean fromTown)
    {
        LiftPlan choice = null;
        double best = -Double.MAX_VALUE;
        for (int i = 0; i < CHOICES; i++)
        {
            final int bottom = fromTown ? network.getTown() : draw(bottoms);
            final LiftPlan lift = new LiftPlan(bottom, draw(tops));
            if (rules.isFair(lift) && !failed.contains(lift) && rules.isFree(lift))
            {
                final double score = rules.getScore(lift) + random.nextDouble() * 0.7;
                if (score > best)
                {
                    best = score;
                    choice = lift;
                }
            }
        }
        return choice;
    }

    /**
     * Draw a cell.
     * 
     * @param cells The cells.
     * @return The cell.
     */
    private int draw(List<Integer> cells)
    {
        return cells.get(random.nextInt(cells.size())).intValue();
    }

    /**
     * Build a lift with its runs.
     * 
     * @param lift The lift.
     * @return <code>true</code> if it is built, <code>false</code> if there is no fair way back.
     */
    private boolean build(LiftPlan lift)
    {
        final Network.Mark mark = network.mark();
        int built = 0;
        if (network.isStation(lift.bottom()) || reach(lift))
        {
            final int most = 1 + random.nextInt(2);
            for (final RunLevel level : RunLevel.draw(random))
            {
                if (built < most && runs.open(lift.top(), lift.bottom(), level) != RunPlanner.NO_WAY)
                {
                    built++;
                }
            }
        }
        if (built == 0)
        {
            network.undo(mark);
            return false;
        }
        return finish(lift, mark);
    }

    /**
     * Add a lift with its stations, or remove its runs if it is not linked both ways with the town.
     * 
     * @param lift The lift.
     * @param mark The plan before its runs.
     * @return <code>true</code> if it is added.
     */
    private boolean finish(LiftPlan lift, Network.Mark mark)
    {
        network.getLifts().add(lift);
        final boolean linked = network.isLinked(lift.bottom(), lift.top());
        if (linked)
        {
            network.addStation(lift.bottom());
            network.addStation(lift.top());
        }
        else
        {
            network.getLifts().remove(lift);
            network.undo(mark);
        }
        return linked;
    }

    /**
     * Open the runs to a new bottom station, and from its top back to the others.
     * 
     * @param lift The lift.
     * @return <code>true</code> if both exist.
     */
    private boolean reach(LiftPlan lift)
    {
        final int bottom = lift.bottom();
        final int top = lift.top();
        final IntPredicate over = cell -> survey.getAltitude(cell) > survey.getAltitude(bottom) + 50
                                          && Survey.getDistance(cell, bottom) < 2800;
        final boolean open = getNearest(bottom, 3, over).anyMatch(cell -> open(cell, bottom));
        return open && getNearest(top,
                                  4,
                                  cell -> cell != top && network.isBottom(cell)
                                          && Survey.getDistance(cell, top) < 3800).anyMatch(cell -> back(lift, cell));
    }

    /**
     * Open one run of any level.
     * 
     * @param from The cell of the top.
     * @param to The cell of the bottom.
     * @return <code>true</code> if there is one.
     */
    private boolean open(int from, int to)
    {
        for (final RunLevel level : RunLevel.draw(random))
        {
            if (runs.open(from, to, level) != RunPlanner.NO_WAY)
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Open one run from an end of a lift down to a station.
     * 
     * @param lift The lift.
     * @param station The cell of the station.
     * @return <code>true</code> if there is one.
     */
    private boolean back(LiftPlan lift, int station)
    {
        final double altitude = survey.getAltitude(station);
        final boolean underTop = altitude < survey.getAltitude(lift.top()) - 70;
        final boolean underBottom = altitude < survey.getAltitude(lift.bottom()) - 40;
        for (final RunLevel level : RunLevel.draw(random))
        {
            if (underTop && runs.open(lift.top(), station, level) != RunPlanner.NO_WAY
                || underBottom && runs.open(lift.bottom(), station, level) != RunPlanner.NO_WAY)
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Get the stations nearest to a cell.
     * 
     * @param cell The cell.
     * @param count The most stations.
     * @param filter Tells the stations wanted.
     * @return The stations, the nearest first.
     */
    private Stream<Integer> getNearest(int cell, int count, IntPredicate filter)
    {
        return network.getStations()
                      .stream()
                      .filter(filter::test)
                      .sorted(Comparator.comparingDouble(station -> Survey.getDistance(station, cell)))
                      .limit(count);
    }
}
