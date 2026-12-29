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
import com.b3dgs.snowcracy.numeric.Grid;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.panorama.Panorama;

/**
 * The strokes of the brush: grains smeared along the way down. On a part of a picture looked at closer, the strokes of
 * the whole picture stay, and finer ones are painted over them.
 */
final class Brush
{
    // CHECKSTYLE OFF: MagicNumber (the shape of a stroke, each read once beside what it does)

    /** The seed of the grains. */
    private static final int SEED = 9;
    /** The pixels between two grains of a stroke. */
    private static final double STEP = 1.3;
    /** Values in the range of an integer. */
    private static final double RANGE = 4294967296.0;

    /**
     * Get the grain of a pixel of an endless paper.
     * 
     * @param x The column.
     * @param y The line.
     * @return The grain, from 0 to 1.
     */
    static float getGrain(int x, int y)
    {
        int hash = x * 0x9E3779B1 ^ y * 0x85EBCA77;
        hash = (hash ^ hash >>> 15) * 0x2C1B3C6D;
        hash = (hash ^ hash >>> 12) * 0x297A2D39;
        return (float) (((hash ^ hash >>> 15) & 0xFFFFFFFFL) / RANGE);
    }

    /** The ways down. */
    private final FallLines lines;
    /** The view. */
    private final Panorama panorama;
    /** The grains, from 0 to 1. */
    private final float[] grains;
    /** The strokes. */
    private final float[] strokes;

    /**
     * Paint the strokes of a whole picture.
     * 
     * @param lines The ways down.
     */
    Brush(FallLines lines)
    {
        this(lines, createGrains(lines.getPanorama()));
        paint();
    }

    /**
     * Paint the strokes of a part of a picture looked at closer.
     * 
     * @param lines The ways down.
     * @param whole The strokes of the whole picture.
     */
    Brush(FallLines lines, Brush whole)
    {
        this(lines, createFineGrains(lines.getPanorama()));
        paint();
        final double zoom = panorama.getZoom();
        final double fine = 0.66 * Math.min(1, zoom - 1);
        final Grid strong = new Grid(whole.panorama.getWidth(), whole.panorama.getHeight(), whole.strokes);
        for (int i = 0; i < strokes.length; i++)
        {
            final double x = (panorama.getLeft() + i % panorama.getWidth() + 0.5) / zoom - 0.5;
            final int line = i / panorama.getWidth();
            final double y = (panorama.getTop() + line + 0.5) / zoom - 0.5;
            strokes[i] = (float) (strong.sample(x, y) * 0.95 + strokes[i] * fine);
        }
    }

    /**
     * Prepare the strokes.
     * 
     * @param lines The ways down.
     * @param grains The grains.
     */
    private Brush(FallLines lines, float[] grains)
    {
        super();
        this.lines = lines;
        this.grains = grains;
        panorama = lines.getPanorama();
        strokes = new float[grains.length];
    }

    /**
     * Create the grains of a whole picture.
     * 
     * @param panorama The view.
     * @return The grains, from 0 to 1.
     */
    private static float[] createGrains(Panorama panorama)
    {
        final float[] grains = new float[panorama.getWidth() * panorama.getHeight()];
        final RandomSource random = new RandomSource(SEED);
        for (int i = 0; i < grains.length; i++)
        {
            grains[i] = (float) random.nextDouble();
        }
        return grains;
    }

    /**
     * Create the grains of a part of a picture: those of a pixel, and larger ones between them and those of the whole
     * picture.
     * 
     * @param panorama The view.
     * @return The grains, about from 0 to 1.
     */
    private static float[] createFineGrains(Panorama panorama)
    {
        final float[] grains = new float[panorama.getWidth() * panorama.getHeight()];
        final double large = 0.75 * Maths.clamp(panorama.getZoom() / 2 - 1, 0, 1);
        for (int i = 0; i < grains.length; i++)
        {
            final int x = panorama.getLeft() + i % panorama.getWidth();
            final int y = panorama.getTop() + i / panorama.getWidth();
            final double coarse = getGrain(Math.floorDiv(x, 3) + 7919, Math.floorDiv(y, 3)) - 0.5;
            grains[i] = (float) (getGrain(x, y) + large * coarse);
        }
        return grains;
    }

    /**
     * Paint every stroke.
     */
    private void paint()
    {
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
