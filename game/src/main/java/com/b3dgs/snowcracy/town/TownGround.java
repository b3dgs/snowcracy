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
package com.b3dgs.snowcracy.town;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.numeric.Noise;

/**
 * The ground of a town: a clearing in the forest, crossed by the road of the valley. The same area always has the same.
 */
public final class TownGround
{
    /** The columns and the rows. */
    public static final int SIZE = 60;
    /** The pictures of trees. */
    public static final int TREES = 4;
    /** The nature of a cell with a rock, after the trees. */
    public static final int ROCK = TREES + 1;
    /** The sum of the column and of the row in the middle. */
    private static final int MIDDLE = SIZE - 1;
    /** Half of what the clearing takes from left to right, in cells. */
    private static final double HALF_WIDTH = 20;
    /** Half of what it takes from top to bottom, in cells. */
    private static final double HALF_HEIGHT = 17.5;
    /** How much its edge moves, in cells. */
    private static final double EDGE = 5;
    /** The size of the bends of its edge, in cells. */
    private static final double BENDS = 6;
    /** The first column the road of the valley can take. */
    private static final int FIRST_ROAD = 31;
    /** The columns it can take. */
    private static final int ROADS = 3;
    /** The trees of a hundred cells in the forest. */
    private static final int FOREST = 78;
    /** The trees of a hundred cells in the clearing. */
    private static final int LONELY = 7;
    /** The rocks of a hundred cells. */
    private static final int ROCKS = 2;
    /** The numbers drawn for a cell. */
    private static final int HUNDRED = 100;
    /** Makes the seed of the ground other than the ones of the area. */
    private static final long SPREAD = 32_452_843;

    /** Whether each cell can be used. */
    private final boolean[] buildable = new boolean[SIZE * SIZE];
    /** What grows on each cell. */
    private final byte[] nature = new byte[SIZE * SIZE];
    /** The column of the road of the valley. */
    private final int road;
    /** What the random numbers are drawn from. */
    private final long seed;

    /**
     * Create the ground.
     * 
     * @param area The seed of the area.
     */
    public TownGround(long area)
    {
        super();
        seed = RandomSource.mix64(area * SPREAD);
        final RandomSource random = new RandomSource(seed);
        road = FIRST_ROAD + random.nextInt(ROADS);
        final Noise noise = new Noise(seed);
        for (int ty = 0; ty < SIZE; ty++)
        {
            for (int tx = 0; tx < SIZE; tx++)
            {
                final int index = ty * SIZE + tx;
                final double edge = EDGE * noise.get(tx / BENDS, ty / BENDS);
                buildable[index] = Math.abs(tx + ty - MIDDLE) <= HALF_WIDTH + edge
                                   && Math.abs(ty - tx) <= HALF_HEIGHT + Math.min(0, edge);
                nature[index] = draw(random, buildable[index] ? LONELY : FOREST);
            }
        }
    }

    /**
     * Draw what grows on a cell.
     * 
     * @param random The random numbers.
     * @param trees The trees of a hundred cells.
     * @return What grows, 0 for nothing.
     */
    private static byte draw(RandomSource random, int trees)
    {
        final int drawn = random.nextInt(HUNDRED);
        final int tree = 1 + random.nextInt(TREES);
        if (drawn < trees)
        {
            return (byte) tree;
        }
        return (byte) (drawn >= HUNDRED - ROCKS ? ROCK : 0);
    }

    /**
     * Tell whether something can be built on a cell.
     * 
     * @param tx The column.
     * @param ty The row.
     * @return <code>true</code> if it can.
     */
    public boolean isBuildable(int tx, int ty)
    {
        return isInside(tx, ty) && buildable[ty * SIZE + tx];
    }

    /**
     * Get what grows on a cell with nothing on it.
     * 
     * @param tx The column.
     * @param ty The row.
     * @return A tree from 1 to {@link #TREES}, {@link #ROCK}, 0 for nothing.
     */
    public int getNature(int tx, int ty)
    {
        return nature[ty * SIZE + tx];
    }

    /**
     * Get the road of the valley.
     * 
     * @return Its column: it takes it from one end to the other.
     */
    public int getRoad()
    {
        return road;
    }

    /**
     * Get what the random numbers of this ground are drawn from.
     * 
     * @return The seed.
     */
    long getSeed()
    {
        return seed;
    }

    /**
     * Tell whether a cell exists.
     * 
     * @param tx The column.
     * @param ty The row.
     * @return <code>true</code> if it does.
     */
    public static boolean isInside(int tx, int ty)
    {
        return tx >= 0 && ty >= 0 && tx < SIZE && ty < SIZE;
    }
}
