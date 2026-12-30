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
package com.b3dgs.snowcracy.map;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.resort.ResortPlanner;
import com.b3dgs.snowcracy.resort.Text;
import com.b3dgs.snowcracy.terrain.MapSettings;

/**
 * A resort beside the one of the player. It is known by its name and the way to it; its mountain and its lifts are
 * created when its panel of the map is unfolded.
 * 
 * @param side Its side: -1 at the left of the area of the player, 1 at its right.
 * @param far <code>true</code> beyond a deep valley, <code>false</code> on the same range, over a pass.
 * @param settings What its area is made from.
 * @param name Its name.
 * @param share The share of its area that has lifts, from 0 to 1.
 */
public record Neighbor(int side, boolean far, MapSettings settings, Text name, double share)
{
    /** The chance to have a neighbor on the other side as well. */
    private static final double SECOND = 0.6;
    /** The smallest share of the area of a neighbor that has lifts. */
    private static final double SMALL = 0.45;
    /** The beds of a village without lifts. */
    private static final int VILLAGE = 1100;
    /** The beds a whole resort has more. */
    private static final int TOWN = 3000;
    /** What a neighbor may have more. */
    private static final double MORE = 0.4;

    /**
     * Create the neighbors of an area. The same area always has the same ones.
     * 
     * @param area What the area is made from.
     * @param home The name of its resort.
     * @return The neighbors, one or two.
     */
    static List<Neighbor> createAll(MapSettings area, Text home)
    {
        final RandomSource random = new RandomSource(RandomSource.mix64(area.seed() * 6_700_417 + 21));
        final int side = random.nextDouble() < 0.5 ? -1 : 1;
        final boolean far = random.nextDouble() < 0.5;
        final List<Neighbor> neighbors = new ArrayList<>();
        neighbors.add(create(area, random, side, far, List.of(home)));
        if (random.nextDouble() < SECOND)
        {
            // Both ways to a neighbor are then on the map.
            neighbors.add(create(area, random, -side, !far, List.of(home, neighbors.get(0).name)));
        }
        return List.copyOf(neighbors);
    }

    /**
     * Create a neighbor.
     * 
     * @param area What the area of the player is made from.
     * @param random The random numbers of the neighbors.
     * @param side Its side.
     * @param far Whether it is beyond a deep valley.
     * @param taken The names of the other resorts.
     * @return The neighbor.
     */
    private static Neighbor create(MapSettings area, RandomSource random, int side, boolean far, List<Text> taken)
    {
        final long seed = RandomSource.mix64(area.seed() * 31 + 7 * side) >>> 24;
        final MapSettings settings = new MapSettings(seed,
                                                     area.maxHeight(),
                                                     area.maxSlope(),
                                                     area.flatness(),
                                                     area.trees(),
                                                     area.liftAccess(),
                                                     area.exposure());
        return new Neighbor(side,
                            far,
                            settings,
                            ResortPlanner.getName(seed, taken),
                            SMALL + MORE * random.nextDouble());
    }

    /**
     * Get the size of its town, which goes with its lifts.
     * 
     * @return The beds.
     */
    public int getBeds()
    {
        return (int) Math.round(VILLAGE + TOWN * share);
    }
}
