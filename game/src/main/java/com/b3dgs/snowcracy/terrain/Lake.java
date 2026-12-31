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

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.numeric.Field;
import com.b3dgs.snowcracy.numeric.Maths;

/**
 * A lake on the river of the valley.
 */
final class Lake
{
    // CHECKSTYLE OFF: MagicNumber (weights that shape the lake, each read once beside what it shapes)

    /** Places tried for the lake. */
    private static final int TRIES = 20;
    /** Points of the shore read to find the level of the water. */
    private static final int SHORE = 40;

    /** Its place from left to right. */
    private final double u;
    /** Its place from front to back. */
    private final double v;
    /** Half its width. */
    private final double width;
    /** Half its depth. */
    private final double depth;
    /** The phase of the bends of its shore. */
    private final double phase;

    /**
     * Create a lake.
     * 
     * @param massif The shape of the massif.
     * @param random The generator of the area.
     * @param u Its place from left to right.
     */
    private Lake(Massif massif, RandomSource random, double u)
    {
        super();
        this.u = u;
        width = 0.03 + 0.03 * random.nextDouble();
        depth = 0.009 + 0.007 * random.nextDouble();
        v = massif.getValley(u) + depth * 0.7;
        phase = random.nextDouble() * 6.3;
    }

    /**
     * Create a lake.
     * 
     * @param place Its place.
     * @param random The generator of the area.
     */
    Lake(Oval place, RandomSource random)
    {
        super();
        u = place.u();
        v = place.v();
        width = place.width();
        depth = place.depth();
        phase = random.nextDouble() * 6.3;
    }

    /**
     * Dig a lake away from the village, when there is a place for it.
     * 
     * @param massif The shape of the massif.
     * @param random The generator of the area.
     * @param ground The heights, changed.
     * @param water The cells of the lake, set to 1.
     */
    static void dig(Massif massif, RandomSource random, Field ground, float[] water)
    {
        for (int i = 0; i < TRIES; i++)
        {
            final double u = 0.24 + 0.52 * random.nextDouble();
            if (Math.abs(u - massif.getVillageU()) > 0.13)
            {
                new Lake(massif, random, u).dig(ground, water);
                break;
            }
        }
    }

    /**
     * Dig the lake.
     * 
     * @param ground The heights, changed.
     * @param water The cells of the lake, set to 1.
     */
    void dig(Field ground, float[] water)
    {
        final double level = getLevel(ground);
        final float[] heights = ground.grid().getValues();
        final int size = ground.grid().getWidth();
        for (int i = 0; i < heights.length; i++)
        {
            final double distance = getDistance(ground.getU(i % size), ground.getV(i / size));
            if (distance < 1)
            {
                heights[i] = (float) level;
                water[i] = 1;
            }
            else if (distance < 1.6)
            {
                heights[i] = (float) Maths.mix(heights[i],
                                               Maths.clamp(heights[i], level, level + 8),
                                               Maths.smooth(1.6, 1.0, distance));
            }
        }
    }

    /**
     * Get the level of the water: the lowest height of the shore.
     * 
     * @param ground The heights.
     * @return The level, in meters.
     */
    private double getLevel(Field ground)
    {
        double level = Double.MAX_VALUE;
        for (int i = 0; i < SHORE; i++)
        {
            final double angle = i * 2 * Math.PI / SHORE;
            level = Math.min(level, ground.get(u + Maths.cos(angle) * width, v + Maths.sin(angle) * depth));
        }
        return level;
    }

    /**
     * Get the distance of a place from the middle of the lake.
     * 
     * @param placeU The place from left to right.
     * @param placeV The place from front to back.
     * @return The distance, 1 on the shore.
     */
    private double getDistance(double placeU, double placeV)
    {
        final double x = (placeU - u) / width;
        final double y = (placeV - v) / depth;
        final double angle = Maths.angle(y, x);
        return Maths.length(x, y) / (1 + 0.18 * Maths.sin(angle * 3 + phase) + 0.1 * Maths.sin(angle * 5 + phase * 2));
    }
}
