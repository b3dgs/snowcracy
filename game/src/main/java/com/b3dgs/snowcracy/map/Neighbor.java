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
import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.terrain.Fold;
import com.b3dgs.snowcracy.terrain.MapSettings;
import com.b3dgs.snowcracy.terrain.Ridge;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * A resort beside the one of the player. It is known by its name and the way to it; its mountain and its lifts are
 * created when its panel of the map is unfolded.
 * 
 * @param side Its side: -1 at the left of the area of the player, 1 at its right, {@link #OPPOSITE} behind its ridge.
 * @param far <code>true</code> beyond a deep valley, <code>false</code> on the same range.
 * @param settings What its area is made from.
 * @param name Its name.
 * @param share The share of its area that has lifts, from 0 for a free mountain above a village to 1.
 */
public record Neighbor(int side, boolean far, MapSettings settings, Text name, double share)
{
    /** The side of the neighbor of the opposite valley. */
    public static final int OPPOSITE = 2;
    /** The chance to have a neighbor on the other side as well. */
    private static final double SECOND = 0.6;
    /** The smallest share of the area of a neighbor that has lifts. */
    private static final double SMALL = 0.45;
    /** What a neighbor may have more. */
    private static final double MORE = 0.4;

    /**
     * Create the neighbors of an area. The same area always has the same ones. A side without a resort has a free
     * mountain.
     * 
     * @param area What the area is made from.
     * @param home The name of its resort.
     * @return The neighbors, one on each side of the area and the last one in the opposite valley.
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
        final List<Text> taken = new ArrayList<>(List.of(home));
        neighbors.forEach(neighbor -> taken.add(neighbor.name));
        neighbors.add(create(area, random, OPPOSITE, false, taken));
        if (neighbors.size() == 2)
        {
            taken.add(neighbors.get(1).name);
            neighbors.add(1, create(area, 0, -side, !far, taken));
        }
        return List.copyOf(neighbors);
    }

    /**
     * Create a neighboring resort.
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
        return create(area, SMALL + MORE * random.nextDouble(), side, far, taken);
    }

    /**
     * Create a neighbor.
     * 
     * @param area What the area of the player is made from.
     * @param share The share of its area that has lifts.
     * @param side Its side.
     * @param far Whether it is beyond a deep valley.
     * @param taken The names of the other places.
     * @return The neighbor.
     */
    private static Neighbor create(MapSettings area, double share, int side, boolean far, List<Text> taken)
    {
        final long seed = RandomSource.mix64(area.seed() * 31 + 7 * side) >>> 24;
        final Exposure exposure = side == OPPOSITE ? area.exposure().getOpposite() : area.exposure();
        final MapSettings settings = new MapSettings(seed,
                                                     area.maxHeight(),
                                                     area.maxSlope(),
                                                     area.flatness(),
                                                     area.trees(),
                                                     area.liftAccess(),
                                                     exposure);
        return new Neighbor(side, far, settings, ResortPlanner.getName(seed, taken), share);
    }

    /**
     * Tell whether nobody built lifts there.
     * 
     * @return <code>true</code> for a free mountain.
     */
    public boolean isFree()
    {
        return share <= 0;
    }

    /**
     * Tell whether it is in the opposite valley.
     * 
     * @return <code>true</code> behind the ridge, <code>false</code> beside the area.
     */
    public boolean isOpposite()
    {
        return side == OPPOSITE;
    }

    /**
     * Create the ground of the neighbor.
     * 
     * @param first The ground of the area of the player.
     * @return The ground, which goes on from the first one, or is behind its ridge.
     */
    Terrain createTerrain(Terrain first)
    {
        return isOpposite() ? new Terrain(settings, new Ridge(first))
                            : new Terrain(settings, new Fold(first, side, far));
    }
}
