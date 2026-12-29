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
package com.b3dgs.snowcracy.terrain;

import java.util.Arrays;

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * The snow of a day as the map shows it: its depth on each side of the mountain and what stays on the trees, from the
 * lowest altitude to the highest one. It never changes.
 */
public final class SnowDepths
{
    /** Deep snow everywhere, on the trees too. */
    public static final SnowDepths DEEP = new SnowDepths(0,
                                                         1,
                                                         new double[]
                                                         {
                                                             500, 500, 500, 500, 500, 500, 500, 500
                                                         },
                                                         new double[]
                                                         {
                                                             1, 1
                                                         });

    /** The sides: north, east, south and west. */
    private static final int SIDES = 4;
    /** The depth that hides half of what is seen on the ground, in centimeters. */
    private static final double HALF = 25;
    /** The change of what is seen on the ground that is worth another picture. */
    private static final double SEEN = 0.04;
    /** The change of the snow on the trees that is worth another picture. */
    private static final double SEEN_ON_TREES = 0.08;

    /** The lowest altitude, in meters. */
    private final double base;
    /** The meters from an altitude to the next one. */
    private final double step;
    /** The depths, in centimeters, for the north, the east, the south then the west, from the lowest altitude. */
    private final double[] depths;
    /** The snow on the trees, from 0 to 1, from the lowest altitude. */
    private final double[] trees;

    /**
     * Create the snow of a day.
     * 
     * @param base The lowest altitude, in meters.
     * @param step The meters from an altitude to the next one.
     * @param depths The depths, in centimeters, for the north, the east, the south then the west, each from the lowest
     *            altitude.
     * @param trees The snow on the trees, from 0 to 1, from the lowest altitude.
     */
    public SnowDepths(double base, double step, double[] depths, double[] trees)
    {
        super();
        if (trees.length < 2 || depths.length != trees.length * SIDES)
        {
            throw new IllegalArgumentException(depths.length + " depths and " + trees.length + " on the trees");
        }
        this.base = base;
        this.step = step;
        this.depths = depths.clone();
        this.trees = trees.clone();
    }

    /**
     * Get the number of altitudes.
     * 
     * @return The number, at least 2.
     */
    public int size()
    {
        return trees.length;
    }

    /**
     * Get the place of an altitude among those known.
     * 
     * @param altitude The altitude, in meters.
     * @return The place, from 0 to the last one.
     */
    public double getPlace(double altitude)
    {
        return Maths.clamp((altitude - base) / step, 0, trees.length - 1.0);
    }

    /**
     * Get the depth on a side between two of them.
     * 
     * @param index The index of the altitude.
     * @param northward How much the side looks at the north, from -1 to 1.
     * @param eastward How much the side looks at the east, from -1 to 1. Both are 0 on flat ground.
     * @return The depth, in centimeters.
     */
    public double getDepth(int index, double northward, double eastward)
    {
        final double north = depths[index];
        final double east = depths[trees.length + index];
        final double south = depths[2 * trees.length + index];
        final double west = depths[(SIDES - 1) * trees.length + index];
        final double flat = (north + east + south + west) / SIDES;
        final double first = northward * northward;
        final double second = eastward * eastward;
        return flat * (1 - first - second)
               + (northward > 0 ? north : south) * first
               + (eastward > 0 ? east : west) * second;
    }

    /**
     * Get the snow on the trees.
     * 
     * @param index The index of the altitude.
     * @return The snow, from 0 for none to 1 for trees all white.
     */
    public double getTrees(int index)
    {
        return trees[index];
    }

    /**
     * Tell whether the map changes with another snow.
     * 
     * @param other The other snow.
     * @return <code>true</code> if the change is seen.
     */
    public boolean isFar(SnowDepths other)
    {
        boolean far = trees.length != other.trees.length;
        for (int i = 0; i < trees.length && !far; i++)
        {
            far = Math.abs(trees[i] - other.trees[i]) > SEEN_ON_TREES;
        }
        for (int i = 0; i < depths.length && !far; i++)
        {
            far = Math.abs(getSeen(depths[i]) - getSeen(other.depths[i])) > SEEN;
        }
        return far;
    }

    /**
     * Get how much of the ground a depth hides, on average.
     * 
     * @param depth The depth, in centimeters.
     * @return The share, from 0 to 1.
     */
    private static double getSeen(double depth)
    {
        return depth / (depth + HALF);
    }

    @Override
    public int hashCode()
    {
        return 31 * Arrays.hashCode(depths) + Arrays.hashCode(trees);
    }

    @Override
    public boolean equals(Object object)
    {
        return object instanceof final SnowDepths other
               && Double.compare(base, other.base) == 0
               && Double.compare(step, other.step) == 0
               && Arrays.equals(depths, other.depths)
               && Arrays.equals(trees, other.trees);
    }

    @Override
    public String toString()
    {
        return "SnowDepths[base=" + base + ", depths=" + Arrays.toString(depths) + "]";
    }
}
