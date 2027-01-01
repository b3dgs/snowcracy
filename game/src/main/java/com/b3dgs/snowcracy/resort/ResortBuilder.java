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

/**
 * Makes a resort from another one with other lifts and runs. The stations are the ends of the lifts, and the ends of
 * the runs are found again from where they are: a run is linked to a station or to a run as soon as there is one at its
 * end.
 */
final class ResortBuilder
{
    /** The resort before. */
    private final Resort origin;
    /** The stations, the one of the town first. */
    private final List<Station> stations = new ArrayList<>();
    /** The lifts. */
    private final List<Cable> cables = new ArrayList<>();
    /** The runs. */
    private final List<Run> runs;

    /**
     * Create the builder with the lifts and runs of a resort.
     * 
     * @param origin The resort.
     */
    ResortBuilder(Resort origin)
    {
        super();
        this.origin = origin;
        for (final Lift lift : origin.lifts())
        {
            cables.add(new Cable(lift, origin.stations().get(lift.from()), origin.stations().get(lift.to())));
        }
        runs = new ArrayList<>(origin.runs());
    }

    /**
     * Add a lift.
     * 
     * @param name Its name.
     * @param draft Its measures.
     */
    void addLift(Text name, LiftDraft draft)
    {
        cables.add(createCable(name, draft));
    }

    /**
     * Give a lift another type or another line. It keeps its name.
     * 
     * @param index The index of the lift.
     * @param draft The lift as it becomes.
     */
    void setLift(int index, LiftDraft draft)
    {
        cables.set(index, createCable(cables.get(index).lift.name(), draft));
    }

    /**
     * Remove a lift.
     * 
     * @param index The index of the lift.
     */
    void removeLift(int index)
    {
        cables.remove(index);
    }

    /**
     * Add a run.
     * 
     * @param name Its name.
     * @param draft Its line.
     */
    void addRun(Text name, RunDraft draft)
    {
        runs.add(new Run(name, draft.grade(), RunEnd.LOOSE, RunEnd.LOOSE, draft.path(), draft.profile()));
    }

    /**
     * Remove a run.
     * 
     * @param index The index of the run.
     */
    void removeRun(int index)
    {
        runs.remove(index);
    }

    /**
     * Create the resort.
     * 
     * @return The resort.
     */
    Resort build()
    {
        stations.clear();
        stations.add(origin.stations().get(0));
        final List<Lift> lifts = new ArrayList<>();
        for (final Cable cable : cables)
        {
            final Lift lift = cable.lift;
            lifts.add(new Lift(lift.name(),
                               lift.type(),
                               addStation(cable.from),
                               addStation(cable.to),
                               lift.middle(),
                               cable.hasMidStation() ? addStation(lift.middle()) : RunEnd.NONE,
                               lift.length(),
                               lift.rise()));
        }
        final List<Run> linked = new ArrayList<>();
        for (final Run run : runs)
        {
            linked.add(new Run(run.name(),
                               run.grade(),
                               link(run, run.path().getPoint(0)),
                               link(run, run.path().getPoint(run.path().size() - 1)),
                               run.path(),
                               run.profile()));
        }
        return new Resort(origin.name(),
                          stations,
                          lifts,
                          linked,
                          Service.create(stations, lifts),
                          origin.town(),
                          origin.peaks(),
                          getCannons(),
                          origin.trails(),
                          origin.blasts());
    }

    /**
     * Get the snow cannons: they stay as long as their run.
     * 
     * @return The cannons.
     */
    private List<CannonLine> getCannons()
    {
        final List<CannonLine> cannons = new ArrayList<>(origin.cannons());
        cannons.removeIf(line -> runs.stream().noneMatch(run -> run.path() == line.path()));
        return cannons;
    }

    /**
     * Create a lift between its stations.
     * 
     * @param name Its name.
     * @param draft The lift.
     * @return The lift, without the indexes of its stations.
     */
    private static Cable createCable(Text name, LiftDraft draft)
    {
        final Lift lift = new Lift(name,
                                   draft.type(),
                                   0,
                                   0,
                                   draft.middle(),
                                   RunEnd.NONE,
                                   draft.length(),
                                   draft.rise());
        return new Cable(lift, draft.from(), draft.to());
    }

    /**
     * Add a station, unless there is one there.
     * 
     * @param station The station.
     * @return Its index.
     */
    private int addStation(Station station)
    {
        final int known = findStation(station.getPoint());
        if (known == RunEnd.NONE)
        {
            stations.add(station);
        }
        return known == RunEnd.NONE ? stations.size() - 1 : known;
    }

    /**
     * Find a station.
     * 
     * @param point Its place.
     * @return Its index, {@link RunEnd#NONE} if there is none.
     */
    private int findStation(GroundPoint point)
    {
        for (int i = 0; i < stations.size(); i++)
        {
            if (stations.get(i).getPoint().isSame(point))
            {
                return i;
            }
        }
        return RunEnd.NONE;
    }

    /**
     * Find what the end of a run is linked to.
     * 
     * @param run The run.
     * @param point The place of its end.
     * @return A station, else another run, else nothing.
     */
    private RunEnd link(Run run, GroundPoint point)
    {
        final int station = findStation(point);
        return station == RunEnd.NONE ? linkRun(run, point) : new RunEnd(station, RunEnd.NONE);
    }

    /**
     * Find the run that the end of a run is on.
     * 
     * @param run The run.
     * @param point The place of its end.
     * @return The other run, else nothing.
     */
    private RunEnd linkRun(Run run, GroundPoint point)
    {
        for (int i = 0; i < runs.size(); i++)
        {
            final Path path = runs.get(i).path();
            if (path != run.path() && path.getPoint(path.getNearest(point)).isSame(point))
            {
                return new RunEnd(RunEnd.NONE, i);
            }
        }
        return RunEnd.LOOSE;
    }

    /**
     * A lift between its stations.
     * 
     * @param lift The lift, whose indexes of stations are not read.
     * @param from The bottom station.
     * @param to The top station.
     */
    private record Cable(Lift lift, Station from, Station to)
    {
        /**
         * Tell whether skiers get on and off in the middle.
         * 
         * @return <code>true</code> if there is a mid station.
         */
        private boolean hasMidStation()
        {
            return lift.middle() != null && lift.type().getFamily().hasMidStation();
        }
    }
}
