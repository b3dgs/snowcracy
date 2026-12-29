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

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.Network.LiftPlan;
import com.b3dgs.snowcracy.resort.Service.Kind;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Turns the plan into the resort, with the names.
 */
final class Publisher // CHECKSTYLE IGNORE LINE: ClassDataAbstractionCoupling|TrailingComment
{
    // CHECKSTYLE OFF: MagicNumber (limits of the kinds of lifts, each read once beside what it limits)

    /** The top stations with services. */
    private static final int MAX_TOPS = 4;

    /** The ground. */
    private final Survey survey;
    /** The plan. */
    private final Network network;
    /** Gives the names. */
    private final Names names;

    /**
     * Create the publisher.
     * 
     * @param survey The ground.
     * @param network The plan.
     * @param names Gives the names.
     */
    Publisher(Survey survey, Network network, Names names)
    {
        super();
        this.survey = survey;
        this.network = network;
        this.names = names;
    }

    /**
     * Create the resort.
     * 
     * @param town The town.
     * @return The resort.
     */
    Resort publish(Town town)
    {
        final Text name = names.drawTown();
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
                          createServices(stations, lifts),
                          town,
                          new PeakFinder(survey).find(names));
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
        final LiftType type;
        if (plan.bottom() == network.getTown() && rise > 330)
        {
            type = LiftType.GONDOLA;
        }
        else if (length > 1500 || rise > 450)
        {
            type = LiftType.EXPRESS;
        }
        else
        {
            type = length > 750 ? LiftType.CHAIR : LiftType.DRAG;
        }
        return new Lift(names.drawLift(), type, getStation(plan.bottom()), getStation(plan.top()), length, rise);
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
        final Path path = new Path(line.points());
        return new Run(names.drawRun(),
                       Grade.of(line.steepest() * 100),
                       createEnd(plan.start()),
                       createEnd(plan.end()),
                       path,
                       new RunProfile(line.length(),
                                      line.drop(),
                                      100 * line.drop() / Math.max(1, path.getLength()),
                                      100 * line.steepest(),
                                      line.climb()));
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

    /**
     * Create the services, in the town and at the highest lifts.
     * 
     * @param stations The stations.
     * @param lifts The lifts.
     * @return The services.
     */
    private static List<Service> createServices(List<Station> stations, List<Lift> lifts)
    {
        final List<Service> services = new ArrayList<>();
        services.add(new Service(Kind.INFO, 0));
        services.add(new Service(Kind.PARKING, 0));
        services.add(new Service(Kind.RESCUE, 0));
        services.add(new Service(Kind.SKI_SCHOOL, 0));
        final int[] tops = lifts.stream()
                                .filter(lift -> lift.type() != LiftType.DRAG)
                                .map(Lift::to)
                                .distinct()
                                .sorted(Comparator.comparingDouble(top -> -stations.get(top).altitude()))
                                .limit(MAX_TOPS)
                                .mapToInt(Integer::intValue)
                                .toArray();
        for (int i = 0; i < tops.length; i++)
        {
            services.add(new Service(i % 2 == 0 ? Kind.RESTAURANT : Kind.VIEWPOINT, tops[i]));
        }
        if (tops.length > 0)
        {
            services.add(new Service(Kind.RESCUE, tops[0]));
        }
        return services;
    }
}
