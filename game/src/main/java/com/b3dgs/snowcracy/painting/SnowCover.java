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
import com.b3dgs.snowcracy.terrain.SnowLines;

/**
 * Tells how much snow each pixel of a picture shows: its altitude for the snow, and the side it looks at.
 */
final class SnowCover
{
    // CHECKSTYLE OFF: MagicNumber (weights of the snow, each read once beside what it weighs)

    /** The steps from one side to the opposite one, for each of the two directions: an odd count has a flat middle. */
    private static final int STEPS = 11;
    /** The altitude of what never changes: the sky, the far ranges. */
    private static final float NEVER = Float.POSITIVE_INFINITY;
    /** Half of the height over which the snow ends, in meters. */
    private static final double EDGE = 30;

    /** The altitudes, in meters. */
    private final float[] altitudes;
    /** The sides, as a step to the north and a step to the east. */
    private final byte[] sides;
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
            System.arraycopy(altitudes, (y + margin) * width + margin, kept.altitudes, y * side, side);
            System.arraycopy(sides, (y + margin) * width + margin, kept.sides, y * side, side);
        }
        return kept;
    }

    /**
     * Set a pixel of the ski area.
     * 
     * @param index Its index.
     * @param altitude Its altitude for the snow, in meters.
     * @param spot Its ground.
     */
    void set(int index, double altitude, Spot spot)
    {
        altitudes[index] = (float) altitude;
        final double right = -spot.getSlopeX();
        final double back = -spot.getSlopeY();
        final double north = right * northX + back * northY;
        final double east = right * northY - back * northX;
        // Gentle ground is between flat and its side.
        final double length = Math.max(0.25, Maths.length(right, back));
        sides[index] = (byte) (getStep(north / length) * STEPS + getStep(east / length));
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
        sides[index] = (byte) (getStep(0) * STEPS + getStep(0));
    }

    /**
     * Get the altitudes where the snow ends, for each side.
     * 
     * @param lines Where the snow ends.
     * @return The altitudes, in meters.
     */
    static float[] getEnds(SnowLines lines)
    {
        final float[] ends = new float[STEPS * STEPS];
        for (int i = 0; i < ends.length; i++)
        {
            final double north = getShare(i / STEPS);
            final double east = getShare(i % STEPS);
            final double length = Math.max(1, Maths.length(north, east));
            ends[i] = (float) lines.get(north / length, east / length);
        }
        return ends;
    }

    /**
     * Get how much snow a pixel shows.
     * 
     * @param index Its index.
     * @param ends The altitudes where the snow ends, for each side.
     * @return The share, from 0 to 1.
     */
    double get(int index, float[] ends)
    {
        final double over = (double) altitudes[index] - ends[sides[index]];
        final double share;
        if (over >= EDGE)
        {
            share = 1;
        }
        else
        {
            share = over <= -EDGE ? 0 : Maths.smooth(-EDGE, EDGE, over);
        }
        return share;
    }

    /**
     * Get the step of a share.
     * 
     * @param share The share, from -1 to 1.
     * @return The step, from 0.
     */
    private static int getStep(double share)
    {
        return (int) Math.round((share + 1) / 2 * (STEPS - 1));
    }

    /**
     * Get the share of a step.
     * 
     * @param step The step, from 0.
     * @return The share, from -1 to 1.
     */
    private static double getShare(int step)
    {
        return 2.0 * step / (STEPS - 1) - 1;
    }
}
