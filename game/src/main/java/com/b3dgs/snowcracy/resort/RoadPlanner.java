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

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.terrain.Fold;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Builds the roads: one on each side of the valley, and one in hairpins to a hamlet above the town.
 */
final class RoadPlanner
{
    // CHECKSTYLE OFF: MagicNumber (limits of the roads, each read once beside what it limits)

    /** The part of a road of the first panel of the map that is laid again beside the fold, in sides of the area. */
    private static final double BESIDE = 0.01;

    /** The height over the valley from which a town has a road of its own up to it, in meters. */
    private static final double HIGH = 150;
    /** Where this road leaves the valley, at the right of the town, in sides of the area. */
    private static final double ASIDE = 0.2;

    /** The cells a road looks at. */
    private static final int NEAR = 13_000;
    /** The cells a road that climbs from the valley looks at. */
    private static final int FAR = 30_000;

    /** The steepest a road may be: each one only when the one before leads nowhere. */
    private static final double[] GRADES =
    {
        0.1, 0.12, 0.15
    };

    /** The ground. */
    private final Survey survey;
    /** The lifts and runs. */
    private final Network network;
    /** Finds the ways. */
    private final RouteFinder finder;
    /** The generator of the resort. */
    private final RandomSource random;

    /**
     * Create the planner.
     * 
     * @param survey The ground.
     * @param network The lifts and runs.
     * @param finder Finds the ways.
     * @param random The generator of the resort.
     */
    RoadPlanner(Survey survey, Network network, RouteFinder finder, RandomSource random)
    {
        super();
        this.survey = survey;
        this.network = network;
        this.finder = finder;
        this.random = random;
    }

    /**
     * Build the roads.
     * 
     * @param settlement The settlement to complete.
     * @param first The resort of the first panel of the map, whose road goes on here, <code>null</code> to plan it.
     */
    void plan(Settlement settlement, Resort first)
    {
        final Fold fold = survey.getTerrain().getFold();
        final int left = getValleyEnd(0.1);
        final int right = getValleyEnd(0.9);
        final int join = fold == null || first == null ? RouteFinder.NONE : join(settlement, fold, first);
        final boolean joined = join != RouteFinder.NONE;
        final int start = descend(settlement);
        build(settlement, start, joined && fold.getSide() > 0 ? join : left, 3, 1, NEAR);
        build(settlement, start, joined && fold.getSide() < 0 ? join : right, 1, 1, NEAR);
        final int hamlet = findHamlet();
        if (hamlet != RouteFinder.NONE && build(settlement, network.getTown(), hamlet, 0, 0.8, NEAR))
        {
            settlement.addHamlet(Survey.getPlace(hamlet), 10 + random.nextInt(8), 0.012);
        }
    }

    /**
     * Build the road in hairpins that comes up to a town above the valley.
     * 
     * @param settlement The settlement to complete.
     * @return The cell where it leaves the road of the valley, the town when it is in the valley.
     */
    private int descend(Settlement settlement)
    {
        final int town = network.getTown();
        final double u = Survey.getU(town) + ASIDE;
        final int foot = Survey.getCell(u, survey.getTerrain().getValley(u) + 0.02);
        if (survey.getAltitude(town) - survey.getAltitude(foot) < HIGH)
        {
            return town;
        }
        build(settlement, town, foot, 2, 0.8, FAR);
        return foot;
    }

    /**
     * Go on with the road that comes from the first panel of the map.
     * 
     * @param settlement The settlement.
     * @param fold The fold with this panel.
     * @param first The resort of this panel.
     * @return The cell where the road comes, {@link RouteFinder#NONE} without road.
     */
    private static int join(Settlement settlement, Fold fold, Resort first)
    {
        for (final Path road : first.town().roads())
        {
            final List<Place> points = new ArrayList<>();
            for (int i = 0; i < road.size(); i++)
            {
                final double v = road.getY(i) / Terrain.SIZE;
                final double u = fold.getNewU(road.getX(i) / Terrain.SIZE, v);
                if (fold.getInside(u, v) > -BESIDE)
                {
                    points.add(new Place(u, v));
                }
            }
            if (points.size() > 1)
            {
                final Place end = points.get(points.size() - 1);
                final int cell = Survey.getCell(end.u(), end.v());
                points.add(Survey.getPlace(cell));
                settlement.getRoads().add(points);
                return cell;
            }
        }
        return RouteFinder.NONE;
    }

    /**
     * Get the end of a road along the valley.
     * 
     * @param u The place from left to right.
     * @return The cell.
     */
    private int getValleyEnd(double u)
    {
        return Survey.getCell(u, survey.getTerrain().getValley(u) + 0.014 + 0.01 * random.nextDouble());
    }

    /**
     * Build a road.
     * 
     * @param settlement The settlement to complete.
     * @param from The cell it leaves.
     * @param to The cell it leads to.
     * @param variety Makes it wander, not the same way as those of another number.
     * @param tolerance The most distance from its cells, in cells.
     * @param limit The most cells it looks at.
     * @return <code>true</code> if it is built, <code>false</code> without a gentle way.
     */
    private boolean build(Settlement settlement, int from, int to, int variety, double tolerance, int limit)
    {
        int[] cells = finder.find(from, to, new RoadRule(survey, variety, limit, GRADES[0]));
        for (int i = 1; i < GRADES.length && cells.length == 0; i++)
        {
            cells = finder.find(from, to, new RoadRule(survey, variety, Survey.COUNT, GRADES[i]));
        }
        final boolean found = cells.length > 0;
        if (found)
        {
            settlement.getRoads().add(RoadLine.create(cells, tolerance));
        }
        return found;
    }

    /**
     * Find a place for a hamlet above the town.
     * 
     * @return The cell, {@link RouteFinder#NONE} without a fair place.
     */
    private int findHamlet()
    {
        int found = RouteFinder.NONE;
        double best = -Double.MAX_VALUE;
        for (int cell = 0; cell < Survey.COUNT; cell++)
        {
            if (isFair(cell))
            {
                final double score = random.nextDouble() - survey.getSlope(cell) * 3 + (isBesideLift(cell) ? 1 : 0);
                if (score > best)
                {
                    best = score;
                    found = cell;
                }
            }
        }
        return found;
    }

    /**
     * Tell whether the foot of a lift is near a cell: skiers can start there too.
     * 
     * @param cell The cell.
     * @return <code>true</code> if one is.
     */
    private boolean isBesideLift(int cell)
    {
        return network.getLifts()
                      .stream()
                      .anyMatch(lift -> lift.bottom() != network.getTown()
                                        && Survey.getDistance(lift.bottom(), cell) < 350);
    }

    /**
     * Tell whether a hamlet may be built on a cell.
     * 
     * @param cell The cell.
     * @return <code>true</code> if it may.
     */
    private boolean isFair(int cell)
    {
        final double rise = survey.getAltitude(cell) - survey.getAltitude(network.getTown());
        final boolean shown = survey.isVisible(cell) && survey.isFramed(cell);
        final boolean free = survey.getSlope(cell) < 0.22 && network.getUse(cell) < 0.1;
        return shown && free
               && Math.abs(rise - 245) < 85
               && Math.abs(Survey.getDistance(cell, network.getTown()) - 1750) < 850;
    }
}
