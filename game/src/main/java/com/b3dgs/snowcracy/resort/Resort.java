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
 */
public record Resort(Text name,
                     List<Station> stations,
                     List<Lift> lifts,
                     List<Run> runs,
                     List<Service> services,
                     Town town,
                     List<Peak> peaks)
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
}
