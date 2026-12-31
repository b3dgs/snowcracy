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
import com.b3dgs.snowcracy.resort.Network.LiftPlan;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Turns the plan into the resort, with the names.
 */
final class Publisher // CHECKSTYLE IGNORE LINE: ClassDataAbstractionCoupling|TrailingComment
{
    /** The ground. */
    private final Survey survey;
    /** The plan. */
    private final Network network;
    /** Gives the types of the lifts. */
    private final LiftAdvisor advisor;
    /** Gives the names. */
    private final Names names;
    /** The mountain made by hand, <code>null</code> for none. */
    private final Design design;

    /**
     * Create the publisher.
     * 
     * @param survey The ground.
     * @param network The plan.
     * @param names Gives the names.
     * @param design The mountain made by hand, <code>null</code> for none.
     */
    Publisher(Survey survey, Network network, Names names, Design design)
    {
        super();
        this.survey = survey;
        this.network = network;
        advisor = new LiftAdvisor(new LiftGround(survey));
        this.names = names;
        this.design = design;
    }

    /**
     * Create the resort.
     * 
     * @param name The name of the resort.
     * @param town The town.
     * @return The resort.
     */
    Resort publish(Text name, Town town)
    {
        // The names of the summits come first: they are the same whatever the lifts and the runs.
        final List<Peak> peaks = new PeakFinder(survey).find(names, design);
        final List<Station> stations = new ArrayList<>();
        network.getStations().forEach(cell -> stations.add(createStation(cell)));
        final List<Lift> lifts = new ArrayList<>();
        network.getLifts().forEach(plan -> lifts.add(createLift(plan)));
        final List<Run> runs = new ArrayList<>();
        network.getRuns().forEach(plan -> runs.add(createRun(plan)));
        return new Resort(name,
                          List.copyOf(stations),
                          List.copyOf(lifts),
                          List.copyOf(runs),
                          Service.create(stations, lifts),
                          town,
                          peaks);
    }

    /**
     * Create a station.
     * 
     * @param cell Its cell.
     * @return The station.
     */
    private Station createStation(int cell)
    {
        return new Station(Survey.getU(cell) * Terrain.SIZE,
                           Survey.getV(cell) * Terrain.SIZE,
                           survey.getAltitude(cell));
    }

    /**
     * Create a lift.
     * 
     * @param plan Its plan.
     * @return The lift.
     */
    private Lift createLift(LiftPlan plan)
    {
        final double rise = survey.getAltitude(plan.top()) - survey.getAltitude(plan.bottom());
        final double length = Maths.length(Survey.getDistance(plan.bottom(), plan.top()), rise);
        final LiftType chosen = network.getType(plan);
        final LiftType type = chosen != null ? chosen : advisor.suggest(List.of(createStation(plan.bottom()).getPoint(),
                                                      createStation(plan.top()).getPoint()),
                                              length,
                                              rise,
                                              plan.bottom() == network.getTown());
        return new Lift(names.drawLift(),
                        type,
                        getStation(plan.bottom()),
                        getStation(plan.top()),
                        null,
                        RunEnd.NONE,
                        length,
                        rise);
    }

    /**
     * Create a run.
     * 
     * @param plan Its plan.
     * @return The run.
     */
    private Run createRun(RunPlan plan)
    {
        final RunLine line = plan.line();
        return new Run(names.drawRun(),
                       Grade.of(line.steepest() * 100),
                       createEnd(plan.start()),
                       createEnd(plan.end()),
                       new Path(line.points()),
                       line.createProfile());
    }

    /**
     * Create the end of a run.
     * 
     * @param end Its plan.
     * @return The end.
     */
    private RunEnd createEnd(RunPlan.End end)
    {
        final boolean station = end.node() < Survey.COUNT;
        return new RunEnd(station ? getStation(end.node()) : RunEnd.NONE, end.run());
    }

    /**
     * Get the index of a station.
     * 
     * @param cell Its cell.
     * @return The index.
     */
    private int getStation(int cell)
    {
        return network.getStations().indexOf(Integer.valueOf(cell));
    }
}
