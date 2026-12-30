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
    // CHECKSTYLE OFF: MagicNumber (chances and sizes of the neighbors, each read once beside what it is)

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
        if (random.nextDouble() < 0.6)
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
                            0.45 + 0.4 * random.nextDouble());
    }
}
