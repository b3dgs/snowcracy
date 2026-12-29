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

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.numeric.Maths;

/**
 * The lines of the streets of a town: rows that follow the ground, one under the other.
 */
final class StreetPlan
{
    // CHECKSTYLE OFF: MagicNumber (the shape of the streets, each read once beside what it does)

    /** The number of streets. */
    static final int COUNT = 5;
    /** The distance between two streets, in sides of the area. */
    private static final double PITCH = 0.0165;
    /** The length of each street on a side of the town, in sides of the area. */
    private static final double[] LENGTHS =
    {
        0.058, 0.072, 0.074, 0.06, 0.042
    };

    /** The place of the town. */
    private final Place center;
    /** How much the streets go down to the right. */
    private final double lean;
    /** How much the streets are bent. */
    private final double bow;
    /** Where each street starts. */
    private final double[] left = new double[COUNT];
    /** Where each street ends. */
    private final double[] right = new double[COUNT];

    /**
     * Draw the streets.
     * 
     * @param center The place of the town.
     * @param random The generator of the resort.
     */
    StreetPlan(Place center, RandomSource random)
    {
        super();
        this.center = center;
        lean = (random.nextDouble() - 0.5) * 0.05;
        bow = 0.5 + 1.3 * random.nextDouble();
    }

    /**
     * Draw the ends of a street.
     * 
     * @param street The number of the street.
     * @param random The generator of the resort.
     */
    void draw(int street, RandomSource random)
    {
        left[street] = center.u() - LENGTHS[street] * (0.75 + 0.5 * random.nextDouble());
        right[street] = center.u() + LENGTHS[street] * (0.75 + 0.5 * random.nextDouble());
    }

    /**
     * Get where a street starts.
     * 
     * @param street The number of the street, the highest first.
     * @return The place from left to right.
     */
    double getLeft(int street)
    {
        return left[street];
    }

    /**
     * Get where a street ends.
     * 
     * @param street The number of the street, the highest first.
     * @return The place from left to right.
     */
    double getRight(int street)
    {
        return right[street];
    }

    /**
     * Get a place on a street.
     * 
     * @param street The number of the street, the highest first.
     * @param u The place from left to right.
     * @return The place.
     */
    Place getPlace(int street, double u)
    {
        final double off = u - center.u();
        return new Place(u,
                         center.v() + 0.006
                            - PITCH * street * (1 - 1.1 * Math.abs(off))
                            + lean * off
                            + bow * off * off * (street - 1.5) * 0.5
                            + 0.0009 * Maths.sin(u * 130 + street * 2));
    }
}
