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

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.numeric.Noise;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.terrain.Fold;
import com.b3dgs.snowcracy.terrain.MapSettings;
import com.b3dgs.snowcracy.terrain.Preview;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Paints a small picture of an area from its shape alone, to choose it before it is made.
 */
public final class Miniature
{
    // CHECKSTYLE OFF: MagicNumber (weights and colors of the picture, each read once beside what it paints)

    /** The width of the picture, in pixels. */
    public static final int WIDTH = 224;
    /** The height of the picture, in pixels. */
    public static final int HEIGHT = 144;
    /** Columns of the ground. */
    private static final int COLUMNS = 112;
    /** Lines of the ground, from front to back. */
    private static final int LINES = 120;
    /** Where the ground starts, in sides of the area. */
    private static final double FRONT = 0.09;
    /** Where the ground ends, in sides of the area. */
    private static final double BACK = 0.95;

    /** The shape of the area. */
    private final Preview area;
    /** Cuts the computation into slices. */
    private final Pause pause;
    /** The heights of the ground, line by line. */
    private final double[] heights = new double[(COLUMNS + 1) * LINES];
    /** The pixels, row by row. */
    private final int[] pixels = new int[WIDTH * HEIGHT];

    /**
     * Prepare a picture.
     * 
     * @param settings What the area is made from.
     * @param pause Cuts the computation into slices.
     */
    private Miniature(MapSettings settings, Pause pause)
    {
        super();
        this.pause = pause;
        area = new Preview(settings);
    }

    /**
     * Paint the picture of an area.
     * 
     * @param settings What the area is made from.
     * @param pause Cuts the computation into slices.
     * @return The pixels, row by row, opaque.
     */
    public static int[] paint(MapSettings settings, Pause pause)
    {
        final Miniature picture = new Miniature(settings, pause);
        picture.measure();
        picture.paintSky();
        for (int x = 0; x < WIDTH; x++)
        {
            pause.take();
            picture.paintColumn(x);
        }
        return picture.pixels;
    }

    /**
     * Give a picture another size: each pixel takes the mean of what it covers.
     * 
     * @param picture The pixels from {@link #paint(MapSettings, Pause)}.
     * @param width The new width, in pixels.
     * @param height The new height, in pixels.
     * @return The pixels, row by row, opaque.
     */
    public static int[] resize(int[] picture, int width, int height)
    {
        final int[] pixels = new int[width * height];
        for (int i = 0; i < pixels.length; i++)
        {
            final int x = i % width;
            final int y = i / width;
            final int left = x * WIDTH / width;
            final int top = y * HEIGHT / height;
            final int right = Math.max(left + 1, (x + 1) * WIDTH / width);
            final int bottom = Math.max(top + 1, (y + 1) * HEIGHT / height);
            pixels[i] = getMean(picture, left, top, right, bottom);
        }
        return pixels;
    }

    /**
     * Get the mean color of a part of a picture.
     * 
     * @param picture The pixels.
     * @param left The first column.
     * @param top The first row.
     * @param right The column after the last one.
     * @param bottom The row after the last one.
     * @return The color, opaque.
     */
    private static int getMean(int[] picture, int left, int top, int right, int bottom)
    {
        int red = 0;
        int green = 0;
        int blue = 0;
        for (int y = top; y < bottom; y++)
        {
            for (int x = left; x < right; x++)
            {
                final int color = picture[y * WIDTH + x];
                red += color >> 16 & 0xFF;
                green += color >> 8 & 0xFF;
                blue += color & 0xFF;
            }
        }
        final int count = (right - left) * (bottom - top);
        return 0xFF000000 | red / count << 16 | green / count << 8 | blue / count;
    }

    /**
     * Get the place of a line of the ground.
     * 
     * @param line The line.
     * @return The place from front to back.
     */
    private static double getV(double line)
    {
        return FRONT + (BACK - FRONT) * line / (LINES - 1);
    }

    /**
     * Get the place of a column of the picture.
     * 
     * @param share The place on the picture, from 0 at the left to 1.
     * @param v The place from front to back.
     * @return The place from left to right.
     */
    private static double getU(double share, double v)
    {
        return 0.5 + (share - 0.5) * Fold.WIDTH * (1 + Fold.DEPTH * v);
    }

    /**
     * Get the row of a place.
     * 
     * @param v The place from front to back.
     * @param height The height over the lowest ground, in meters.
     * @return The row, from the top.
     */
    private static double getY(double v, double height)
    {
        final double ground = 0.33 + 0.72 * Maths.pow(Math.max(0, 1 - v), 1.35);
        return HEIGHT * (ground - height / 1000 * 0.24 / (1 + Fold.DEPTH * v));
    }

    /**
     * Measure the ground.
     */
    private void measure()
    {
        for (int i = 0; i < heights.length; i++)
        {
            pause.take(i, 8);
            final int line = i / (COLUMNS + 1);
            final double v = getV(line);
            heights[i] = area.getHeight(getU(i % (COLUMNS + 1) / (double) COLUMNS, v), v);
        }
    }

    /**
     * Get the height of the ground between its columns.
     * 
     * @param x The column of the picture.
     * @param line The line of the ground.
     * @return The height, in meters.
     */
    private double getHeight(double x, int line)
    {
        final double place = Maths.clamp(x * COLUMNS / WIDTH, 0, COLUMNS - 0.001);
        final int left = (int) place;
        final int index = line * (COLUMNS + 1) + left;
        return Maths.mix(heights[index], heights[index + 1], place - left);
    }

    /**
     * Paint the sky and the ranges behind.
     */
    private void paintSky()
    {
        for (int x = 0; x < WIDTH; x++)
        {
            pause.take();
            final double far = getRange(x, 4, 70, 1.35);
            final double near = getRange(x, 5, 20, 1);
            for (int y = 0; y < HEIGHT; y++)
            {
                int color = Tone.mix(0xFF0A5DA6, 0xFF35A3D8, y / (HEIGHT * 0.36));
                if (y >= near)
                {
                    color = Tone.mix(0xFFA9D0EC, 0xFFEAF4FB, (y - near) / 24);
                }
                else if (y >= far)
                {
                    color = Tone.mix(0xFF6CAFDD, 0xFF96C8E8, (y - far) / 20);
                }
                pixels[y * WIDTH + x] = color;
            }
        }
    }

    /**
     * Get the row of a range behind.
     * 
     * @param x The column.
     * @param summits How many summits it has, more or less.
     * @param place Where its summits come from.
     * @param high Its height, 1 for the nearest range.
     * @return The row, from the top.
     */
    private double getRange(double x, double summits, double place, double high)
    {
        final double shape = 0.77 * area.getNoise().getRidged(x / WIDTH * summits + place, place / 3, 4);
        return getY(BACK, area.getRanges() * (high + shape));
    }

    /**
     * Paint a column from the front to the back: what is lower behind what is painted stays hidden.
     * 
     * @param x The column.
     */
    private void paintColumn(int x)
    {
        int top = HEIGHT;
        for (int line = 0; line < LINES; line++)
        {
            final double v = getV(line);
            final double height = getHeight(x, line);
            final int row = Math.max(0, (int) getY(v, height));
            if (row < top)
            {
                final int color = getColor(x, line, height);
                for (int y = row; y < top; y++)
                {
                    pixels[y * WIDTH + x] = getGround(color, x, y, line, height);
                }
                top = row;
            }
        }
    }

    /**
     * Get the color of the snow or of the rock.
     * 
     * @param x The column.
     * @param line The line of the ground.
     * @param height The height, in meters.
     * @return The color.
     */
    private int getColor(int x, int line, double height)
    {
        final double v = getV(line);
        final double u = getU(x / (double) WIDTH, v);
        if (area.isLake(u, v))
        {
            return 0xFF2E9CC0;
        }
        final double wide = Terrain.SIZE * (getU(1, v) - getU(0, v)) * 4 / WIDTH;
        final double slopeX = (getHeight(x + 2.0, line) - getHeight(x - 2.0, line)) / wide;
        final int before = Math.max(0, line - 1);
        final int after = Math.min(LINES - 1, line + 1);
        final double deep = Terrain.SIZE * (getV(after) - getV(before));
        final double slopeY = (getHeight(x, after) - getHeight(x, before)) / deep;
        final double light = area.getSun().getLight(slopeX, slopeY);
        final int snow = light > 0.55 ? Tone.mix(0xFFCBE6F7, 0xFFFFFFFF, (light - 0.55) / 0.2)
                                      : Tone.mix(0xFF2F7FBE, 0xFFCBE6F7, light / 0.55);
        final double rock = Maths.smooth(0.62, 0.95, Maths.length(slopeX, slopeY))
                            * Maths.smooth(0.2, 0.5, height / area.getTreeLine())
                            * Maths.smooth(-0.1, 0.25, area.getNoise().get(u * 60, v * 60));
        return Tone.mix(snow, light > 0.5 ? 0xFFB08B58 : 0xFF5C5A5E, rock);
    }

    /**
     * Get the color of a pixel of the ground: a tree, a house, or what is under them.
     * 
     * @param ground The color of the ground.
     * @param x The column.
     * @param y The row.
     * @param line The line of the ground.
     * @param height The height, in meters.
     * @return The color.
     */
    private int getGround(int ground, int x, int y, int line, double height)
    {
        final double v = getV(line);
        final double u = getU(x / (double) WIDTH, v);
        final Noise noise = area.getNoise();
        final double grain = noise.get(x * 0.9 + 0.3, y * 1.1 + 0.7);
        if (area.getVillage(u, v) < 1)
        {
            return grain > 0.05 ? Tone.mix(0xFF7A4A2C, 0xFFC98B52, grain) : ground;
        }
        final double trees = area.getSettings().trees();
        final double forest = noise.getFractal(u * 9 + 2, v * 9 + 5, 3) + trees - 0.55
                              - Maths.smooth(0.8, 1.1, height / area.getTreeLine());
        final boolean covered = trees > 0 && !area.isLake(u, v) && forest + grain * 0.35 > 0;
        return covered ? Tone.mix(0xFF4D7F92, 0xFF24505F, 0.5 + grain) : ground;
    }
}
