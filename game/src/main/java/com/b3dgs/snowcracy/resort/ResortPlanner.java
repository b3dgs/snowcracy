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
import java.util.Collection;
import java.util.List;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.terrain.Ridge;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Lays a resort on the ground: the town, lifts between real knolls and benches, runs found on the real slopes, roads,
 * buildings and names. Every station is linked both ways with the town.
 */
public final class ResortPlanner // CHECKSTYLE IGNORE LINE: ClassDataAbstractionCoupling|TrailingComment
{
    // CHECKSTYLE OFF: MagicNumber (the seeds and the ground of the town, each read once beside what it is)

    /** How close a summit is on both sides of a ridge, in meters. */
    private static final double SAME = 500;

    /** The most ski routes, and the most cross-country ski trails, of a resort made by chance. */
    private static final int MOST = 2;

    /** The ground. */
    private final Survey survey;
    /** The seed of the area. */
    private final long seed;
    /** The plan. */
    private final Network network;
    /** Gives the names. */
    private final Names names;
    /** The resort of the first panel of the map, <code>null</code> to plan it. */
    private final Resort first;
    /** The name of the resort. */
    private final Text name;
    /** The lifts and runs made by hand, <code>null</code> to plan them. */
    private final Design design;
    /** The runs made by hand without a fair way. */
    private final List<Design.RunLink> missing = new ArrayList<>();

    /**
     * Get the name of a resort before it is planned.
     * 
     * @param seed The seed of its area.
     * @param taken The names of the other resorts of the map.
     * @return The name.
     */
    public static Text getName(long seed, Collection<Text> taken)
    {
        final Names names = createNames(seed);
        Text name = names.drawTown();
        while (taken.contains(name))
        {
            name = names.drawTown();
        }
        return name;
    }

    /**
     * Create what gives the names of an area.
     * 
     * @param seed The seed of the area.
     * @return The names.
     */
    private static Names createNames(long seed)
    {
        return new Names(new RandomSource(seed * 15_485_863 + 5));
    }

    /**
     * Create the planner.
     * 
     * @param terrain The ground.
     * @param panorama The view of the map: the resort is planned to be read on it.
     */
    public ResortPlanner(Terrain terrain, Panorama panorama)
    {
        this(terrain, panorama, null, null);
    }

    /**
     * Create the planner of a resort beside another one.
     * 
     * @param terrain The ground, which goes on from the first panel of the map.
     * @param panorama The view of the map: the resort is planned to be read on it.
     * @param first The resort of the first panel, whose names are not given again and whose road goes on,
     *            <code>null</code> to plan it.
     * @param name The name of the resort, <code>null</code> to draw it.
     */
    public ResortPlanner(Terrain terrain, Panorama panorama, Resort first, Text name)
    {
        super();
        this.first = first;
        survey = new Survey(terrain, panorama);
        seed = terrain.getSettings().getGroundSeed();
        network = new Network(findTown());
        design = Designs.get(terrain.getSettings().area());
        names = createNames(seed);
        // Drawn even when it is given: the other names stay the same.
        final Text drawn = names.drawTown();
        if (name == null)
        {
            this.name = design == null ? drawn : new Text(design.key());
        }
        else
        {
            this.name = name;
        }
        if (first != null)
        {
            names.take(first);
        }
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
        if (design == null)
        {
            lifts.plan();
            lifts.planBeginners();
            new SectorLinks(survey, network, runs, random).plan();
        }
        else
        {
            missing.addAll(new DesignPlanner(survey, network, runs).plan(design));
            lifts.planBeginners();
        }
        return complete(settle(finder, random));
    }

    /**
     * Add what skiers do away from the groomed runs, where the ground is good for it: not every resort has some.
     * 
     * @param resort The resort, with its runs and roads.
     * @return The resort with its ski routes and cross-country ski trails.
     */
    private Resort complete(Resort resort)
    {
        if (design == null)
        {
            final Resort marked = new SkiRoutePlanner(survey, names).plan(resort, MOST);
            return new NordicPlanner(survey, names, 0.012).plan(marked, MOST);
        }
        final Resort marked = new SkiRoutePlanner(survey, names).plan(resort, design.routes());
        // Who draws a mountain chooses its trails: they may climb more.
        return new NordicPlanner(survey, names, 0.016).plan(marked, design.trails());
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
     * Get the runs made by hand that the ground does not allow.
     * 
     * @return The runs, none for a good drawing, or before {@link #plan()}.
     */
    List<Design.RunLink> getMissing()
    {
        return missing;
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
        new RoadPlanner(survey, network, finder, random).plan(settlement, first);
        new TownPlanner(settlement, random).plan();
        final Resort resort = new Publisher(survey, network, names, design).publish(name, settlement.getResult());
        return first != null && survey.getTerrain().isOpposite() ? nameSummits(resort) : resort;
    }

    /**
     * Give the summits of the ridge the names and the altitudes they have on the other side.
     * 
     * @param resort The resort.
     * @return The resort with these names.
     */
    private Resort nameSummits(Resort resort)
    {
        final List<Peak> peaks = new ArrayList<>();
        for (final Peak peak : resort.peaks())
        {
            final double x = Ridge.getOtherU(peak.x() / Terrain.SIZE) * Terrain.SIZE;
            final double y = Ridge.getOtherV(peak.y() / Terrain.SIZE) * Terrain.SIZE;
            Peak named = peak;
            for (final Peak other : first.peaks())
            {
                if (Maths.length(other.x() - x, other.y() - y) < SAME)
                {
                    named = new Peak(other.name(), peak.x(), peak.y(), other.altitude());
                }
            }
            peaks.add(named);
        }
        return new Resort(resort.name(),
                          resort.stations(),
                          resort.lifts(),
                          resort.runs(),
                          resort.services(),
                          resort.town(),
                          List.copyOf(peaks));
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
