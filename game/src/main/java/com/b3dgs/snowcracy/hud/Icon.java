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
package com.b3dgs.snowcracy.hud;

import com.b3dgs.lionengine.graphics.PixelBuffer;

/**
 * The icon of a button, drawn over the plate at the size of its text.
 * 
 * @param name The name, not the same for two icons.
 * @param picture The picture, square, with straight opacity.
 * @param strength The opacity it is drawn with, from 0 to 1.
 */
record Icon(String name, PixelBuffer picture, double strength)
{
    /** The largest value of a channel. */
    private static final int CHANNEL = 0xFF;
    /** The place of the opacity in a color. */
    private static final int ALPHA = 24;
    /** The place of each other channel in a color. */
    private static final int[] SHIFTS =
    {
        16, 8, 0
    };
    /** An opaque color without light. */
    private static final int OPAQUE = 0xFF000000;

    /**
     * Get how much of a pixel of the picture is in a pixel of the icon, along one direction.
     * 
     * @param pixel The pixel of the picture.
     * @param from The start of the pixel of the icon, in pixels of the picture.
     * @param to Its end.
     * @return The length of the part they share.
     */
    private static double getShare(int pixel, double from, double to)
    {
        return Math.max(0, Math.min(to, pixel + 1.0) - Math.max(from, pixel));
    }

    /**
     * Draw the icon over opaque pixels: each one takes the mean of what it covers in the picture.
     * 
     * @param pixels The pixels, row by row.
     * @param width The width of a row.
     * @param left The first column of the icon.
     * @param top The first line of the icon.
     * @param side Its width and its height, in pixels.
     */
    void draw(int[] pixels, int width, int left, int top, int side)
    {
        final double step = (double) picture.getWidth() / side;
        for (int y = 0; y < side; y++)
        {
            for (int x = 0; x < side; x++)
            {
                final int index = (top + y) * width + left + x;
                pixels[index] = cover(pixels[index], x * step, y * step, step);
            }
        }
    }

    /**
     * Cover a color with a part of the picture.
     * 
     * @param ground The color, opaque.
     * @param x The first column of the part.
     * @param y The first line of the part.
     * @param size Its width and its height.
     * @return The color, opaque.
     */
    private int cover(int ground, double x, double y, double size)
    {
        final double[] light = new double[SHIFTS.length];
        double cover = 0;
        final int wide = (int) Math.min(picture.getWidth(), Math.ceil(x + size)) - (int) x;
        final int count = ((int) Math.min(picture.getHeight(), Math.ceil(y + size)) - (int) y) * wide;
        for (int i = 0; i < count; i++)
        {
            final int column = (int) x + i % wide;
            final int row = (int) y + i / wide;
            final int color = picture.getPixel(column, row);
            final double weight = getShare(column, x, x + size)
                                  * getShare(row, y, y + size)
                                  * (color >>> ALPHA)
                                  * strength
                                  / (size * size * CHANNEL);
            cover += weight;
            for (int j = 0; j < SHIFTS.length; j++)
            {
                light[j] += weight * (color >> SHIFTS[j] & CHANNEL);
            }
        }
        int covered = OPAQUE;
        for (int i = 0; i < SHIFTS.length; i++)
        {
            final double value = light[i] + (1 - cover) * (ground >> SHIFTS[i] & CHANNEL);
            covered |= (int) Math.min(CHANNEL, Math.round(value)) << SHIFTS[i];
        }
        return covered;
    }
}
