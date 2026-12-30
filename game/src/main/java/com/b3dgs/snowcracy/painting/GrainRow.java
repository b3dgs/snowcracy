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

import com.b3dgs.snowcracy.numeric.Noise;
import com.b3dgs.snowcracy.panorama.Panorama;

/**
 * The noise of a grain, computed a whole row of the picture at a time: it is far shorter than one pixel at a time. The
 * same place of the picture has the same noise on every part of it.
 */
final class GrainRow
{
    // CHECKSTYLE OFF: MagicNumber (weights of the octaves, each read once beside what it weighs)

    /** The noise of the area. */
    private final Noise noise;
    /** The view. */
    private final Panorama panorama;
    /** The grain. */
    private final Grain grain;
    /** The finer grains seen from close: none for the whole picture, one more each time it is twice as large. */
    private final double detail;
    /** The noise of the row. */
    private final double[] values;
    /** The row, in the picture. */
    private int row = -1;

    /**
     * Create the row.
     * 
     * @param noise The noise of the area.
     * @param panorama The view.
     * @param grain The grain.
     * @param detail The finer grains.
     */
    GrainRow(Noise noise, Panorama panorama, Grain grain, double detail)
    {
        super();
        this.noise = noise;
        this.panorama = panorama;
        this.grain = grain;
        this.detail = detail;
        values = new double[panorama.getWidth()];
    }

    /**
     * Get the noise at a pixel.
     * 
     * @param column The column.
     * @param line The line.
     * @return The noise, about from -1 to 1.
     */
    double get(int column, int line)
    {
        if (line != row)
        {
            row = line;
            compute();
        }
        return values[column];
    }

    /**
     * Compute the noise of the row.
     */
    private void compute()
    {
        Arrays.fill(values, 0);
        if (grain == Grain.DRY)
        {
            addFractal();
            return;
        }
        add(1, 1, grain.getVariety(), 0);
        double share = 0.5;
        double size = 0.5;
        for (int i = 0; i < detail; i++)
        {
            add(share * Math.min(1, detail - i), size, grain.getVariety() + 11.0, 5);
            share *= 0.6;
            size *= 0.5;
        }
    }

    /**
     * Add the octaves of {@link Noise#getFractal(double, double, int)}, whatever the closeness.
     */
    private void addFractal()
    {
        double share = 0.5;
        double size = 1;
        double x = grain.getVariety();
        double y = 0;
        for (int i = 0; i < 3; i++)
        {
            add(share, size, x, y);
            share *= 0.5;
            size /= 2.03;
            x = x * 2.03 + 17;
            y = y * 2.03 + 31;
        }
    }

    /**
     * Add an octave.
     * 
     * @param share Its strength.
     * @param size Its size against the one of the grain.
     * @param x The horizontal place of its first column.
     * @param y The vertical place of its first line.
     */
    private void add(double share, double size, double x, double y)
    {
        final double step = 1 / (panorama.getSize() * grain.getWidth() * size);
        noise.addRow(values,
                     share,
                     new Noise.Row(panorama.getLeft(),
                                   step,
                                   x + (panorama.getMapLeft() - panorama.getLeft()) * step,
                                   (panorama.getTop() + row) / (panorama.getSize() * grain.getHeight() * size) + y));
    }
}
