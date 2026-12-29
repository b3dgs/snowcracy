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

/**
 * Snow for the tests.
 */
public final class SnowSamples
{
    /** The altitudes. */
    private static final int SIZE = 81;
    /** The meters between two altitudes. */
    private static final double STEP = 50;
    /** The depth of a snow that hides nearly all, in centimeters. */
    private static final double DEEP = 300;

    /**
     * Get the same snow everywhere.
     * 
     * @param depth The depth, in centimeters.
     * @param trees The snow on the trees, from 0 to 1.
     * @return The snow.
     */
    public static SnowDepths even(double depth, double trees)
    {
        final double[] depths = new double[SIZE * 4];
        Arrays.fill(depths, depth);
        final double[] boughs = new double[SIZE];
        Arrays.fill(boughs, trees);
        return new SnowDepths(0, STEP, depths, boughs);
    }

    /**
     * Get a deep snow over an altitude and none under it.
     * 
     * @param north The altitude on the north, in meters.
     * @param east The altitude on the east, in meters.
     * @param south The altitude on the south, in meters.
     * @param west The altitude on the west, in meters.
     * @return The snow.
     */
    public static SnowDepths over(double north, double east, double south, double west)
    {
        final double[] lines =
        {
            north, east, south, west
        };
        final double[] depths = new double[SIZE * lines.length];
        for (int i = 0; i < depths.length; i++)
        {
            depths[i] = i % SIZE * STEP >= lines[i / SIZE] ? DEEP : 0;
        }
        return new SnowDepths(0, STEP, depths, new double[SIZE]);
    }

    /**
     * Private.
     */
    private SnowSamples()
    {
        super();
    }
}
