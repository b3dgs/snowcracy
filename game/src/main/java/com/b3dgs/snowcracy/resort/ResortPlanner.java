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

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Lays a resort on the ground: the town, lifts between real knolls and benches, runs found on the real slopes, roads,
 * buildings and names. Every station is linked both ways with the town.
 */
public final class ResortPlanner // CHECKSTYLE IGNORE LINE: ClassDataAbstractionCoupling|TrailingComment
{
    // CHECKSTYLE OFF: MagicNumber (the seeds and the ground of the town, each read once beside what it is)

    /** The ground. */
    private final Survey survey;
    /** The seed of the area. */
    private final long seed;
    /** The plan. */
    private final Network network;
    /** Gives the names. */
    private final Names names;

    /**
     * Create the planner.
     * 
     * @param terrain The ground.
     * @param panorama The view of the map: the resort is planned to be read on it.
     */
    public ResortPlanner(Terrain terrain, Panorama panorama)
    {
        super();
        survey = new Survey(terrain, panorama);
        seed = terrain.getSettings().seed();
        network = new Network(findTown());
        names = new Names(new RandomSource(seed * 15_485_863 + 5));
    }

    /**
     * Plan the resort. A planner plans once.
     * 
     * @return The resort.
     */
    public Resort plan()
    {
        final RandomSource random = createRandom();
        final RouteFinder finder = new RouteFinder(survey.getTerrain().getPause());
        final RunPlanner runs = new RunPlanner(survey, network, finder);
        final LiftPlanner lifts = new LiftPlanner(survey, network, runs, random);
        lifts.plan();
        lifts.planBeginners();
        new SectorLinks(survey, network, runs, random).plan();
        return settle(finder, random);
    }

    /**
     * Plan a part of the resort, as it was while it grew. A planner plans once.
     * 
     * @param share The share of its lifts, from 0 to 1: one of them at least.
     * @return The resort.
     */
    public Resort plan(double share)
    {
        return new Growth(plan()).cut(share);
    }

    /**
     * Plan the town alone, without any lift or run. A planner plans once.
     * 
     * @return The resort.
     */
    public Resort planTown()
    {
        return settle(new RouteFinder(survey.getTerrain().getPause()), createRandom());
    }

    /**
     * Create the editor of the planned resort.
     * 
     * @param resort What {@link #plan()} or {@link #planTown()} gave.
     * @return The editor.
     */
    public ResortEditor createEditor(Resort resort)
    {
        return new ResortEditor(survey, names, resort);
    }

    /**
     * Get the plan of the lifts and runs.
     * 
     * @return The plan, empty before {@link #plan()}.
     */
    Network getNetwork()
    {
        return network;
    }

    /**
     * Create the random numbers of the plan.
     * 
     * @return The random numbers.
     */
    private RandomSource createRandom()
    {
        return new RandomSource(seed * 104_729 + 0x77AA);
    }

    /**
     * Plan the roads, the town and the names around the lifts and the runs.
     * 
     * @param finder Finds the roads.
     * @param random The random numbers.
     * @return The resort.
     */
    private Resort settle(RouteFinder finder, RandomSource random)
    {
        final Settlement settlement = new Settlement(survey, network, random);
        new RoadPlanner(survey, network, finder, random).plan(settlement);
        new TownPlanner(settlement, random).plan();
        return new Publisher(survey, network, names).publish(settlement.getResult());
    }

    /**
     * Find the cell of the town: flat ground near the place the terrain keeps for it.
     * 
     * @return The cell.
     */
    private int findTown()
    {
        final double u = survey.getTerrain().getVillageU();
        final double v = survey.getTerrain().getVillageV();
        int town = Survey.getCell(u, v);
        double best = -Double.MAX_VALUE;
        for (int cell = 0; cell < Survey.COUNT; cell++)
        {
            final double distance = Maths.length((Survey.getU(cell) - u) / 0.03, (Survey.getV(cell) - v) / 0.012);
            final double score = -distance - survey.getSlope(cell) * 4;
            if (distance < 1 && score > best && survey.isUsable(cell) && survey.getSlope(cell) < 0.15)
            {
                best = score;
                town = cell;
            }
        }
        return town;
    }
}
