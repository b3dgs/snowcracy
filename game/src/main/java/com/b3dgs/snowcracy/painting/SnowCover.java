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
package com.b3dgs.snowcracy.painting;

import java.util.Arrays;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.terrain.Exposure;

/**
 * Tells how much snow each pixel of a picture shows. The ground has an altitude, a side it looks at, and a depth of
 * snow that hides it: a thin snow leaves grass and rock in sight, and one that melts ends in patches. The trees keep
 * the snow in their own way: some turn white with little snow, others with a lot.
 */
final class SnowCover
{
    // CHECKSTYLE OFF: MagicNumber (weights of the snow, each read once beside what it weighs)

    /** The altitude of what never changes: the sky, the far ranges. */
    private static final float NEVER = Float.POSITIVE_INFINITY;
    /** The highest value of a byte. */
    private static final int MAX = 255;
    /** The depth that hides what is flat and even, in centimeters. */
    private static final int EVEN = 4;

    /** The altitudes, in meters. */
    private final float[] altitudes;
    /** The sides. */
    private final byte[] sides;
    /** The depths that hide half of the ground, in centimeters. */
    private final byte[] needs;
    /** How much of each pixel is a tree. */
    private final byte[] trees;
    /** The snow from which the tree of each pixel is white. */
    private final byte[] holds;
    /** The part of the north to the right. */
    private final int northX;
    /** The part of the north to the back. */
    private final int northY;

    /**
     * Create the cover of a picture where nothing changes yet.
     * 
     * @param count The number of pixels.
     * @param exposure The side the ground that faces the viewer looks at.
     */
    SnowCover(int count, Exposure exposure)
    {
        this(count, exposure.getNorthX(), exposure.getNorthY());
    }

    /**
     * Create the cover of a picture where nothing changes yet.
     * 
     * @param count The number of pixels.
     * @param northX The part of the north to the right.
     * @param northY The part of the north to the back.
     */
    private SnowCover(int count, int northX, int northY)
    {
        super();
        altitudes = new float[count];
        Arrays.fill(altitudes, NEVER);
        sides = new byte[count];
        needs = new byte[count];
        trees = new byte[count];
        holds = new byte[count];
        this.northX = northX;
        this.northY = northY;
    }

    /**
     * Cut the middle of a square cover.
     * 
     * @param width The width of the square, in pixels.
     * @param margin The pixels to leave on each side.
     * @param side The width and the height to keep, in pixels.
     * @return The part kept.
     */
    SnowCover crop(int width, int margin, int side)
    {
        final SnowCover kept = new SnowCover(side * side, northX, northY);
        for (int y = 0; y < side; y++)
        {
            final int from = (y + margin) * width + margin;
            System.arraycopy(altitudes, from, kept.altitudes, y * side, side);
            System.arraycopy(sides, from, kept.sides, y * side, side);
            System.arraycopy(needs, from, kept.needs, y * side, side);
            System.arraycopy(trees, from, kept.trees, y * side, side);
            System.arraycopy(holds, from, kept.holds, y * side, side);
        }
        return kept;
    }

    /**
     * Set a pixel of the ski area.
     * 
     * @param index Its index.
     * @param altitude Its altitude for the snow, in meters.
     * @param need The depth that hides half of it, in centimeters.
     * @param spot Its ground.
     */
    void set(int index, double altitude, double need, Spot spot)
    {
        altitudes[index] = (float) altitude;
        needs[index] = (byte) Maths.clamp((int) Math.round(need), 1, MAX);
        final double right = -spot.getSlopeX();
        final double back = -spot.getSlopeY();
        final double north = right * northX + back * northY;
        final double east = right * northY - back * northX;
        // Gentle ground is between flat and its side.
        final double length = Math.max(0.25, Maths.length(right, back));
        sides[index] = (byte) SnowDay.getSide(north / length, east / length);
    }

    /**
     * Set a pixel of something that stands on the ground.
     * 
     * @param index The index of the pixel.
     * @param altitude The altitude of its foot, in meters.
     */
    void setFlat(int index, double altitude)
    {
        altitudes[index] = (float) altitude;
        needs[index] = EVEN;
        sides[index] = (byte) SnowDay.FLAT;
        trees[index] = 0;
    }

    /**
     * Add some of a tree to a pixel of the ground.
     * 
     * @param index The index of the pixel.
     * @param share How much of the pixel it hides, from 0 to 1.
     * @param hold The snow from which it is white, from 0 to 1.
     */
    void addTree(int index, double share, double hold)
    {
        final double before = (trees[index] & MAX) / (double) MAX;
        final double after = 1 - (1 - before) * (1 - share);
        final double held = Maths.mix((holds[index] & MAX) / (double) MAX, hold, share / Math.max(share, after));
        trees[index] = (byte) Math.round(after * MAX);
        holds[index] = (byte) Math.round(held * MAX);
    }

    /**
     * Get how much snow a pixel shows.
     * 
     * @param index Its index.
     * @param day The snow of the day.
     * @return The share, from 0 to 1.
     */
    double get(int index, SnowDay day)
    {
        double share = 1;
        final float altitude = altitudes[index];
        if (altitude < NEVER)
        {
            final double need = needs[index] & MAX;
            share = Maths.smooth(0.4 * need, 1.6 * need, day.getDepth(altitude, sides[index]));
            final int tree = trees[index] & MAX;
            if (tree > 0)
            {
                final double hold = (holds[index] & MAX) / (double) MAX;
                final double load = Maths.smooth(hold - 0.12, hold + 0.12, day.getTrees(altitude));
                share = Maths.mix(share, load, tree / (double) MAX);
            }
        }
        return share;
    }
}
