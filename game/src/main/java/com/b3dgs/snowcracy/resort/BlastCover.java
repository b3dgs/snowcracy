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
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Tells which runs the charges of the blasting lines make safe: those whose steepest parts are near and under them.
 */
public final class BlastCover
{
    /** The slope where a charge sets off an avalanche, in percent: 27 degrees. */
    public static final double STEEP = 50;
    /** How far a charge makes the snow safe, in meters. */
    public static final double REACH = 400;
    /** How far over a charge it does, in meters of altitude. */
    private static final double OVER = 40;
    /** The distance between two places read on a run, in meters. */
    private static final double STEP = 40;
    /** The share of these places, the steepest ones, from which an avalanche threatens the run. */
    private static final double THREATENED = 0.25;
    /** The share of them that must be safe. */
    private static final double SAFE = 0.75;

    /** The ground. */
    private final Terrain terrain;
    /** The steepest places of each run already read. */
    private final Map<Path, List<Station>> places = new IdentityHashMap<>();

    /**
     * Create the cover.
     * 
     * @param terrain The ground.
     */
    public BlastCover(Terrain terrain)
    {
        super();
        this.terrain = terrain;
    }

    /**
     * Tell whether a run is safe once charges are dropped.
     * 
     * @param path The line of the run.
     * @param lines The blasting lines that drop their charges.
     * @return <code>true</code> if it is.
     */
    public boolean isSafe(Path path, Collection<BlastLine> lines)
    {
        if (lines.isEmpty())
        {
            return false;
        }
        final List<Station> steepest = places.computeIfAbsent(path, this::findSteepest);
        final long safe = steepest.stream()
                                  .filter(place -> lines.stream().anyMatch(line -> isSafe(place, line)))
                                  .count();
        return safe >= SAFE * steepest.size();
    }

    /**
     * Tell whether a place is safe once the charges of a line are dropped.
     * 
     * @param place The place.
     * @param line The line.
     * @return <code>true</code> if it is.
     */
    private static boolean isSafe(Station place, BlastLine line)
    {
        return line.drops()
                   .stream()
                   .anyMatch(drop -> place.altitude() <= drop.altitude() + OVER
                                     && drop.getPoint().getDistance(place.getPoint()) <= REACH);
    }

    /**
     * Find the steepest places of a run.
     * 
     * @param path The line of the run.
     * @return The places, one at least.
     */
    private List<Station> findSteepest(Path path)
    {
        final List<Station> all = new ArrayList<>();
        GroundPoint last = null;
        for (int i = 0; i < path.size(); i++)
        {
            final GroundPoint point = path.getPoint(i);
            if (last == null || last.getDistance(point) >= STEP)
            {
                all.add(new Station(point.x(),
                                    point.y(),
                                    terrain.getAltitude(point.x() / Terrain.SIZE, point.y() / Terrain.SIZE)));
                last = point;
            }
        }
        all.sort(Comparator.comparingDouble(place -> -terrain.getSlope(place.x(), place.y())));
        return List.copyOf(all.subList(0, Math.max(1, (int) Math.round(THREATENED * all.size()))));
    }
}
