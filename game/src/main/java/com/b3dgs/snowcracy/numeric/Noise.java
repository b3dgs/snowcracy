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
package com.b3dgs.snowcracy.numeric;

import com.b3dgs.lionengine.RandomSource;

/**
 * Smooth noise over the plane, made from a seed, alone or summed at several scales.
 */
public final class Noise
{
    /** Side of the square of random values, which repeats, a power of two. */
    private static final int SIDE = 256;
    /** Mask of a column or a row. */
    private static final int MASK = SIDE - 1;
    /** Bits of a row. */
    private static final int BITS = 8;
    /** Strength of an octave against the one before it. */
    private static final double DECAY = 0.5;
    /** Scale of an octave of the fractal noise against the one before it: not a whole number, to hide the grid. */
    private static final double FRACTAL_SCALE = 2.03;
    /** Horizontal shift of an octave of the fractal noise. */
    private static final double FRACTAL_X = 17;
    /** Vertical shift of an octave of the fractal noise. */
    private static final double FRACTAL_Y = 31;
    /** Scale of an octave of the ridged noise against the one before it. */
    private static final double RIDGED_SCALE = 2.07;
    /** Horizontal shift of an octave of the ridged noise. */
    private static final double RIDGED_X = 13;
    /** Vertical shift of an octave of the ridged noise. */
    private static final double RIDGED_Y = 41;
    /** How fast the details fade away from the crests of the ridged noise. */
    private static final double RIDGED_GAIN = 1.6;

    /** The random values, from -1 to 1. */
    private final float[] values = new float[SIDE * SIDE];

    /**
     * Create the noise.
     * 
     * @param seed The seed.
     */
    public Noise(long seed)
    {
        super();
        final RandomSource random = new RandomSource(seed);
        for (int i = 0; i < values.length; i++)
        {
            values[i] = (float) (random.nextDouble() * 2 - 1);
        }
    }

    /**
     * Get the noise at a place.
     * 
     * @param x The horizontal place, a unit being the size of a bump.
     * @param y The vertical place.
     * @return The noise, from -1 to 1.
     */
    public double get(double x, double y)
    {
        final int column = (int) Math.floor(x);
        final int row = (int) Math.floor(y);
        return get(column, row, Maths.ease(x - column), Maths.ease(y - row));
    }

    /**
     * Get the noise at a place already cut in a square and a place in it.
     * 
     * @param column The column of the square.
     * @param row The row of the square.
     * @param u The share of the next column, from {@link Maths#ease(double)}.
     * @param v The share of the next row, from {@link Maths#ease(double)}.
     * @return The noise, from -1 to 1.
     */
    public double get(int column, int row, double u, double v)
    {
        final double top = getValue(column, row) * (1 - u) + getValue(column + 1, row) * u;
        final double bottom = getValue(column, row + 1) * (1 - u) + getValue(column + 1, row + 1) * u;
        return top * (1 - v) + bottom * v;
    }

    /**
     * Add the noise along a row, far faster than one place at a time.
     * 
     * @param sums The sums to complete, one for each place.
     * @param share The strength of the noise.
     * @param line The places.
     */
    public void addRow(double[] sums, double share, Row line)
    {
        final int row = (int) Math.floor(line.y);
        final double v = Maths.ease(line.y - row);
        int column = Integer.MIN_VALUE;
        double left = 0;
        double rise = 0;
        for (int i = 0; i < sums.length; i++)
        {
            final double x = (line.first + i) * line.step + line.x;
            final int next = (int) Math.floor(x);
            if (next != column)
            {
                column = next;
                left = share * (getValue(column, row) * (1 - v) + getValue(column, row + 1) * v);
                rise = share * (getValue(column + 1, row) * (1 - v) + getValue(column + 1, row + 1) * v) - left;
            }
            sums[i] += left + rise * Maths.ease(x - column);
        }
    }

    /**
     * Get the sum of octaves at a place, each finer and weaker than the one before it.
     * 
     * @param x The horizontal place.
     * @param y The vertical place.
     * @param octaves The number of octaves.
     * @return The sum, about -1 to 1.
     */
    public double getFractal(double x, double y, int octaves)
    {
        double sum = 0;
        double strength = DECAY;
        double px = x;
        double py = y;
        for (int i = 0; i < octaves; i++)
        {
            sum += strength * get(px, py);
            px = px * FRACTAL_SCALE + FRACTAL_X;
            py = py * FRACTAL_SCALE + FRACTAL_Y;
            strength *= DECAY;
        }
        return sum;
    }

    /**
     * Get a sum of octaves with sharp crests and round hollows at a place.
     * 
     * @param x The horizontal place.
     * @param y The vertical place.
     * @param octaves The number of octaves.
     * @return The sum, from 0 to 1.
     */
    public double getRidged(double x, double y, int octaves)
    {
        double sum = 0;
        double strength = DECAY;
        double weight = 1;
        double px = x;
        double py = y;
        for (int i = 0; i < octaves; i++)
        {
            final double crest = 1 - Math.abs(get(px, py));
            final double sharp = crest * crest;
            sum += strength * sharp * weight;
            weight = Math.min(1, sharp * RIDGED_GAIN);
            px = px * RIDGED_SCALE + RIDGED_X;
            py = py * RIDGED_SCALE + RIDGED_Y;
            strength *= DECAY;
        }
        return sum;
    }

    /**
     * Get a random value of the square.
     * 
     * @param column The column, any whole number.
     * @param row The row, any whole number.
     * @return The value, from -1 to 1.
     */
    private float getValue(int column, int row)
    {
        return values[(column & MASK) << BITS | row & MASK];
    }

    /**
     * Places along a row.
     * 
     * @param first The number of the first place, counted from the start of the row.
     * @param step The horizontal distance between two places.
     * @param x The horizontal place of the start of the row.
     * @param y The vertical place of the row.
     */
    public record Row(int first, double step, double x, double y)
    {
        // Values only.
    }
}
