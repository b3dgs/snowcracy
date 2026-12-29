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

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.panorama.Panorama;

/**
 * The strokes of the brush: grains smeared along the way down.
 */
final class Brush
{
    // CHECKSTYLE OFF: MagicNumber (the shape of a stroke, each read once beside what it does)

    /** The seed of the grains. */
    private static final int SEED = 9;
    /** The pixels between two grains of a stroke. */
    private static final double STEP = 1.3;

    /** The ways down. */
    private final FallLines lines;
    /** The view. */
    private final Panorama panorama;
    /** The grains, from 0 to 1. */
    private final float[] grains;
    /** The strokes. */
    private final float[] strokes;

    /**
     * Paint the strokes.
     * 
     * @param lines The ways down.
     */
    Brush(FallLines lines)
    {
        super();
        this.lines = lines;
        panorama = lines.getPanorama();
        grains = new float[panorama.getWidth() * panorama.getHeight()];
        strokes = new float[grains.length];
        final RandomSource random = new RandomSource(SEED);
        for (int i = 0; i < grains.length; i++)
        {
            grains[i] = (float) random.nextDouble();
        }
        for (int i = 0; i < strokes.length; i++)
        {
            lines.getPause().take(i, panorama.getWidth());
            if (panorama.getDepth(i) >= 0)
            {
                strokes[i] = getStroke(i);
            }
        }
    }

    /**
     * Get the stroke on a pixel.
     * 
     * @param index The index of the pixel.
     * @return The stroke, about from -1 to 1.
     */
    float get(int index)
    {
        return strokes[index];
    }

    /**
     * Smear the grains on both sides of a pixel.
     * 
     * @param index The index of the pixel.
     * @return The stroke.
     */
    private float getStroke(int index)
    {
        final int length = panorama.getDepth(index) > 1 ? 6 : 13;
        double sum = grains[index];
        int count = 1;
        for (int side = -1; side <= 1; side += 2)
        {
            final Trail trail = new Trail(lines, index, side * STEP);
            for (int i = 0; i < length && trail.next(); i++)
            {
                sum += grains[trail.getIndex()];
                count++;
            }
        }
        return (float) ((sum / count - 0.5) * Math.sqrt(count) * 1.75);
    }
}
