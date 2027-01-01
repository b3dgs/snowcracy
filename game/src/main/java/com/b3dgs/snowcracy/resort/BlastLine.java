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
 * A light cable on a few pylons over steep slopes, from which small charges set off avalanches on purpose.
 * 
 * @param points The places where the cable turns or ends, in the order they were placed.
 * @param drops The places where a charge is dropped, in the order the carrier reaches them.
 * @param length The length of the cable, in meters.
 */
public record BlastLine(List<Station> points, List<Station> drops, double length)
{
    /** The color on the map. */
    public static final int COLOR = 0xFFD2451E;
    /** The longest distance between two pylons, in meters. */
    private static final double SPAN = 320;

    /**
     * Create a line.
     * 
     * @param points The places where the cable turns or ends, in the order they were placed.
     * @param drops The places where a charge is dropped, in the order the carrier reaches them.
     * @param length The length of the cable, in meters.
     */
    public BlastLine
    {
        points = List.copyOf(points);
        drops = List.copyOf(drops);
    }

    /**
     * Get the cable.
     * 
     * @return The places where it turns or ends.
     */
    public List<GroundPoint> getLine()
    {
        return List.of(points.stream().map(Station::getPoint).toArray(GroundPoint[]::new));
    }

    /**
     * Get the pylons: one at each end and each turn, and as many between them as the cable needs.
     * 
     * @return Their places, along the cable.
     */
    public List<GroundPoint> getPylons()
    {
        final List<GroundPoint> line = getLine();
        final List<GroundPoint> pylons = new ArrayList<>();
        pylons.add(line.get(0));
        for (int i = 1; i < line.size(); i++)
        {
            final int spans = Math.max(1, (int) Math.ceil(line.get(i - 1).getDistance(line.get(i)) / SPAN));
            for (int j = 1; j <= spans; j++)
            {
                pylons.add(line.get(i - 1).mix(line.get(i), (double) j / spans));
            }
        }
        return pylons;
    }

    /**
     * Get the highest place of the cable.
     * 
     * @return The altitude, in meters.
     */
    public double getTop()
    {
        return points.stream().mapToDouble(Station::altitude).max().orElse(0);
    }
}
