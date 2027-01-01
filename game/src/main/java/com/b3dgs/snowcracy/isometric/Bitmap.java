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
package com.b3dgs.snowcracy.isometric;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Arrays;

import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.PngDecoder;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.numeric.PausedStream;

/**
 * A picture with transparent parts, that can be made smaller and mixed with another one.
 */
public final class Bitmap
{
    /** The largest value of a channel. */
    private static final int MOST = 0xFF;
    /** The place of the opacity in a color. */
    private static final int ALPHA = 24;
    /** The place of the red in a color. */
    private static final int RED = 16;
    /** The place of the green in a color. */
    private static final int GREEN = 8;

    /** The channels of a color, the opacity first. */
    private static final int CHANNELS = 4;

    /** The width, in pixels. */
    private final int width;
    /** The height, in pixels. */
    private final int height;
    /** The colors, row by row. */
    private final int[] pixels;

    /**
     * Create a picture.
     * 
     * @param width The width, in pixels.
     * @param pixels The colors, row by row, kept as they are.
     */
    public Bitmap(int width, int... pixels)
    {
        super();
        this.width = width;
        height = pixels.length / width;
        this.pixels = pixels;
    }

    /**
     * Read a picture.
     * 
     * @param resources The game resources.
     * @param key Its file.
     * @param pause Stops for a moment from time to time.
     * @return The picture.
     * @throws UncheckedIOException If it cannot be read.
     */
    public static Bitmap read(Resources resources, ResourceKey key, Pause pause)
    {
        try (InputStream input = new PausedStream(resources.open(key), pause))
        {
            final PixelBuffer buffer = new PngDecoder().decode(input);
            return new Bitmap(buffer.getWidth(), buffer.copyPixels());
        }
        catch (final IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
    }

    /**
     * Get the width.
     * 
     * @return The width, in pixels.
     */
    public int getWidth()
    {
        return width;
    }

    /**
     * Get the height.
     * 
     * @return The height, in pixels.
     */
    public int getHeight()
    {
        return height;
    }

    /**
     * Get the colors.
     * 
     * @return The colors, row by row, not to be changed.
     */
    public int[] getPixels()
    {
        return pixels;
    }

    /**
     * Get a part of the picture.
     * 
     * @param left Its first column.
     * @param top Its first line.
     * @param wide Its width, in pixels.
     * @param high Its height, in pixels.
     * @return The part.
     */
    public Bitmap cut(int left, int top, int wide, int high)
    {
        final int[] part = new int[wide * high];
        for (int y = 0; y < high; y++)
        {
            System.arraycopy(pixels, (top + y) * width + left, part, y * wide, wide);
        }
        return new Bitmap(wide, part);
    }

    /**
     * Get the picture in another size: each pixel is the mean of all it covers, by their opacity.
     * 
     * @param wide The width, in pixels.
     * @param high The height, in pixels.
     * @param pause Stops for a moment from time to time.
     * @return The other picture.
     */
    public Bitmap resize(int wide, int high, Pause pause)
    {
        if (wide == width && high == height)
        {
            return this;
        }
        final int[] sized = new int[wide * high];
        final double[] sums = new double[CHANNELS];
        final double stepX = (double) width / wide;
        final double stepY = (double) height / high;
        for (int y = 0; y < high; y++)
        {
            pause.take();
            for (int x = 0; x < wide; x++)
            {
                sized[y * wide + x] = getMean(x * stepX, y * stepY, stepX, stepY, sums);
            }
        }
        return new Bitmap(wide, sized);
    }

    /**
     * Get the mean color of a part of the picture.
     * 
     * @param left The first column, even in the middle of a pixel.
     * @param top The first line.
     * @param wide The width.
     * @param high The height.
     * @param sums Where to add, to use it again.
     * @return The color.
     */
    private int getMean(double left, double top, double wide, double high, double... sums)
    {
        Arrays.fill(sums, 0);
        double area = 0;
        final int right = Math.min(width, (int) Math.ceil(left + wide));
        final int bottom = Math.min(height, (int) Math.ceil(top + high));
        for (int y = (int) top; y < bottom; y++)
        {
            final double part = Math.min(y + 1.0, top + high) - Math.max(y, top);
            for (int x = (int) left; x < right; x++)
            {
                final double share = part * (Math.min(x + 1.0, left + wide) - Math.max(x, left));
                area += share;
                add(pixels[y * width + x], share, sums);
            }
        }
        int mean = (int) Math.round(sums[0] / area) << ALPHA;
        for (int i = 1; i < CHANNELS && sums[0] > 0; i++)
        {
            mean |= (int) Math.round(sums[i] / sums[0]) << ALPHA - i * GREEN;
        }
        return mean;
    }

    /**
     * Add a color to sums.
     * 
     * @param color The color.
     * @param share How much of it to add.
     * @param sums The opacity, then the other channels by their opacity.
     */
    private static void add(int color, double share, double... sums)
    {
        final double weight = share * (color >>> ALPHA);
        sums[0] += weight;
        for (int i = 1; i < CHANNELS; i++)
        {
            sums[i] += weight * (color >> ALPHA - i * GREEN & MOST);
        }
    }

    /**
     * Mix the picture with another one of the same size.
     * 
     * @param other The other one.
     * @param share The share of the other one, from 0 to 1.
     * @param pause Stops for a moment from time to time.
     * @return The mix.
     */
    public Bitmap mix(Bitmap other, double share, Pause pause)
    {
        if (share <= 0 || share >= 1)
        {
            return share <= 0 ? this : other;
        }
        final int[] mixed = new int[pixels.length];
        for (int i = 0; i < mixed.length; i++)
        {
            pause.take(i, width);
            mixed[i] = mix(pixels[i], other.pixels[i], share);
        }
        return new Bitmap(width, mixed);
    }

    /**
     * Mix two colors, by their opacity.
     * 
     * @param from The first one.
     * @param to The second one.
     * @param share The share of the second one, from 0 to 1.
     * @return The mix.
     */
    private static int mix(int from, int to, double share)
    {
        final double first = (from >>> ALPHA) * (1 - share);
        final double second = (to >>> ALPHA) * share;
        final double all = first + second;
        if (all <= 0)
        {
            return 0;
        }
        int color = (int) Math.round(all) << ALPHA;
        for (int shift = RED; shift >= 0; shift -= GREEN)
        {
            color |= (int) Math.round(((from >> shift & MOST) * first + (to >> shift & MOST) * second) / all) << shift;
        }
        return color;
    }
}
