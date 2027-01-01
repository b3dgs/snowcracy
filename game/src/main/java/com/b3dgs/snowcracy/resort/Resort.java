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
 * A ski resort laid on its area.
 * 
 * @param name The name of its town.
 * @param stations Its stations, the one of the town first.
 * @param lifts Its lifts.
 * @param runs Its runs.
 * @param services Its services.
 * @param town Its town and hamlets.
 * @param peaks The summits around it, the highest first.
 * @param cannons Its snow cannons.
 * @param trails Its cross-country ski trails.
 * @param blasts Its blasting lines.
 */
public record Resort(Text name,
                     List<Station> stations,
                     List<Lift> lifts,
                     List<Run> runs,
                     List<Service> services,
                     Town town,
                     List<Peak> peaks,
                     List<CannonLine> cannons,
                     List<NordicTrail> trails,
                     List<BlastLine> blasts)
{
    /**
     * Create a resort.
     */
    public Resort
    {
        stations = List.copyOf(stations);
        lifts = List.copyOf(lifts);
        runs = List.copyOf(runs);
        services = List.copyOf(services);
        peaks = List.copyOf(peaks);
        cannons = List.copyOf(cannons);
        trails = List.copyOf(trails);
        blasts = List.copyOf(blasts);
    }

    /**
     * Create a resort without blasting lines.
     * 
     * @param name The name of its town.
     * @param stations Its stations, the one of the town first.
     * @param lifts Its lifts.
     * @param runs Its runs.
     * @param services Its services.
     * @param town Its town and hamlets.
     * @param peaks The summits around it, the highest first.
     * @param cannons Its snow cannons.
     * @param trails Its cross-country ski trails.
     */
    public Resort(Text name,
                  List<Station> stations,
                  List<Lift> lifts,
                  List<Run> runs,
                  List<Service> services,
                  Town town,
                  List<Peak> peaks,
                  List<CannonLine> cannons,
                  List<NordicTrail> trails)
    {
        this(name, stations, lifts, runs, services, town, peaks, cannons, trails, List.of());
    }

    /**
     * Create a resort without cross-country ski trails.
     * 
     * @param name The name of its town.
     * @param stations Its stations, the one of the town first.
     * @param lifts Its lifts.
     * @param runs Its runs.
     * @param services Its services.
     * @param town Its town and hamlets.
     * @param peaks The summits around it, the highest first.
     * @param cannons Its snow cannons.
     */
    public Resort(Text name,
                  List<Station> stations,
                  List<Lift> lifts,
                  List<Run> runs,
                  List<Service> services,
                  Town town,
                  List<Peak> peaks,
                  List<CannonLine> cannons)
    {
        this(name, stations, lifts, runs, services, town, peaks, cannons, List.of());
    }

    /**
     * Create a resort with lifts and runs only.
     * 
     * @param name The name of its town.
     * @param stations Its stations, the one of the town first.
     * @param lifts Its lifts.
     * @param runs Its runs.
     * @param services Its services.
     * @param town Its town and hamlets.
     * @param peaks The summits around it, the highest first.
     */
    public Resort(Text name,
                  List<Station> stations,
                  List<Lift> lifts,
                  List<Run> runs,
                  List<Service> services,
                  Town town,
                  List<Peak> peaks)
    {
        this(name, stations, lifts, runs, services, town, peaks, List.of());
    }

    /**
     * Get the run of snow cannons.
     * 
     * @param line The cannons, of this resort.
     * @return The run.
     */
    public Run getRun(CannonLine line)
    {
        for (final Run run : runs)
        {
            if (run.path() == line.path())
            {
                return run;
            }
        }
        throw new IllegalArgumentException("No run for these snow cannons !");
    }

    /**
     * Get the same resort with other snow cannons.
     * 
     * @param others The cannons.
     * @return The resort.
     */
    Resort with(List<CannonLine> others)
    {
        return new Resort(name, stations, lifts, runs, services, town, peaks, others, trails, blasts);
    }

    /**
     * Get the same resort with another level for a run. A run made a ski route loses its snow cannons.
     * 
     * @param index The index of the run.
     * @param grade The level.
     * @return The resort.
     */
    Resort with(int index, Grade grade)
    {
        final Run run = runs.get(index);
        final List<Run> graded = new ArrayList<>(runs);
        graded.set(index, new Run(run.name(), grade, run.start(), run.end(), run.path(), run.profile()));
        final List<CannonLine> others = new ArrayList<>(cannons);
        others.removeIf(line -> grade.isRoute() && line.path() == run.path());
        return new Resort(name, stations, lifts, graded, services, town, peaks, others, trails, blasts);
    }

    /**
     * Get the same resort with one more cross-country ski trail.
     * 
     * @param trail The trail.
     * @return The resort.
     */
    Resort with(NordicTrail trail)
    {
        final List<NordicTrail> others = new ArrayList<>(trails);
        others.add(trail);
        return new Resort(name, stations, lifts, runs, services, town, peaks, cannons, others, blasts);
    }

    /**
     * Get the same resort without a cross-country ski trail.
     * 
     * @param index The index of the trail.
     * @return The resort.
     */
    Resort withoutTrail(int index)
    {
        final List<NordicTrail> others = new ArrayList<>(trails);
        others.remove(index);
        return new Resort(name, stations, lifts, runs, services, town, peaks, cannons, others, blasts);
    }

    /**
     * Get the same resort with one more blasting line.
     * 
     * @param line The line.
     * @return The resort.
     */
    Resort with(BlastLine line)
    {
        final List<BlastLine> others = new ArrayList<>(blasts);
        others.add(line);
        return new Resort(name, stations, lifts, runs, services, town, peaks, cannons, trails, others);
    }

    /**
     * Get the same resort without a blasting line.
     * 
     * @param index The index of the line.
     * @return The resort.
     */
    Resort withoutBlast(int index)
    {
        final List<BlastLine> others = new ArrayList<>(blasts);
        others.remove(index);
        return new Resort(name, stations, lifts, runs, services, town, peaks, cannons, trails, others);
    }

    /**
     * Tell whether there is a station at a place.
     * 
     * @param place The place.
     * @return <code>true</code> if there is.
     */
    public boolean hasStation(GroundPoint place)
    {
        return stations.stream().anyMatch(station -> station.getPoint().isSame(place));
    }

    /**
     * Get the line of a lift.
     * 
     * @param lift The lift.
     * @return Its points, from the bottom to the top: its stations, and its turn if it has one.
     */
    public List<GroundPoint> getLine(Lift lift)
    {
        final GroundPoint from = stations.get(lift.from()).getPoint();
        final GroundPoint to = stations.get(lift.to()).getPoint();
        return lift.middle() == null ? List.of(from, to) : List.of(from, lift.middle().getPoint(), to);
    }

    /**
     * Get how much a lift turns in the middle.
     * 
     * @param lift The lift.
     * @return The angle, in degrees, 0 for a straight line.
     */
    public double getTurn(Lift lift)
    {
        return LiftLine.getTurn(getLine(lift));
    }
}
