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
package com.b3dgs.snowcracy.crowd;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.PngDecoder;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * Small pictures side by side in a file, in the size they are shown at.
 */
public final class PictureSheet
{
    /** The bits of a channel of a color. */
    private static final int CHANNEL = 0xFF;
    /** The place of the opacity in a color. */
    private static final int OPACITY = 24;
    /** The place of each other channel in a color. */
    private static final int[] SHIFTS =
    {
        16, 8, 0
    };

    /** The pictures as they are in the file. */
    private final PixelBuffer sheet;
    /** The textures of the renderer. */
    private final TextureStore textures;
    /** The pictures from left to right. */
    private final int columns;
    /** The pictures from top to bottom. */
    private final int rows;
    /** The texture in the size shown, <code>null</code> before the first one. */
    private Integer texture;
    /** The width of a picture, in pixels. */
    private int width;
    /** The height of a picture, in pixels. */
    private int height;

    /**
     * Load the pictures.
     * 
     * @param resources The game resources.
     * @param textures The textures of the renderer.
     * @param file The file.
     * @param columns The pictures from left to right.
     * @param rows The pictures from top to bottom.
     * @throws UncheckedIOException If they cannot be read.
     */
    public PictureSheet(Resources resources, TextureStore textures, ResourceKey file, int columns, int rows)
    {
        super();
        this.textures = textures;
        this.columns = columns;
        this.rows = rows;
        try (InputStream input = resources.open(file))
        {
            sheet = new PngDecoder().decode(input);
        }
        catch (final IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
    }

    /**
     * Set the width. The height follows.
     * 
     * @param size The width of a picture, in pixels.
     */
    public void setWidth(int size)
    {
        if (size != width)
        {
            close();
            width = size;
            height = Math.max(1, size * columns * sheet.getHeight() / (rows * sheet.getWidth()));
            texture = Integer.valueOf(textures.create(columns * width,
                                                      rows * height,
                                                      resize(columns * width, rows * height)));
        }
    }

    /**
     * Get the height.
     * 
     * @return The height of a picture, in pixels.
     */
    public int getHeight()
    {
        return height;
    }

    /**
     * Draw a picture.
     * 
     * @param commands The frame.
     * @param column Its column in the file.
     * @param row Its row in the file.
     * @param x The column of its middle, in pixels.
     * @param y The line under it, in pixels.
     * @param alpha How opaque it is, from 0 to 1.
     */
    public void draw(CommandBuffer commands, int column, int row, double x, double y, double alpha)
    {
        final double half = width / 2.0;
        final boolean inside = x > -half && x < commands.getLogicalWidth() + half
                               && y > 0 && y < commands.getLogicalHeight() + height;
        if (texture != null && inside)
        {
            commands.add(texture.intValue(), column * width, row * height, width, height)
                    .position((float) (x - half), (float) (y - height))
                    .alpha((float) alpha);
        }
    }

    /**
     * Release the texture.
     */
    public void close()
    {
        if (texture != null)
        {
            textures.release(texture.intValue());
            texture = null;
            width = 0;
        }
    }

    /**
     * Get the pictures in another size: each pixel is the mean of those it covers.
     * 
     * @param width The width of all of them, in pixels.
     * @param height The height of all of them, in pixels.
     * @return The pixels, row by row.
     */
    private int[] resize(int width, int height)
    {
        final int[] pixels = new int[width * height];
        for (int i = 0; i < pixels.length; i++)
        {
            final int x = i % width;
            final int y = i / width;
            final int left = x * sheet.getWidth() / width;
            final int top = y * sheet.getHeight() / height;
            pixels[i] = getMean(left,
                                top,
                                Math.max(left + 1, (x + 1) * sheet.getWidth() / width),
                                Math.max(top + 1, (y + 1) * sheet.getHeight() / height));
        }
        return pixels;
    }

    /**
     * Get the mean color of a part of the file: a transparent pixel gives no color.
     * 
     * @param left The first column.
     * @param top The first line.
     * @param right The column after the last one.
     * @param bottom The line after the last one.
     * @return The color.
     */
    private int getMean(int left, int top, int right, int bottom)
    {
        final int[] sums = new int[SHIFTS.length];
        final int count = (right - left) * (bottom - top);
        int opacity = 0;
        for (int pixel = 0; pixel < count; pixel++)
        {
            final int color = sheet.getPixel(left + pixel % (right - left), top + pixel / (right - left));
            final int weight = color >>> OPACITY;
            opacity += weight;
            for (int i = 0; i < sums.length; i++)
            {
                sums[i] += (color >> SHIFTS[i] & CHANNEL) * weight;
            }
        }
        int mean = opacity / count << OPACITY;
        for (int i = 0; i < sums.length && opacity > 0; i++)
        {
            mean |= sums[i] / opacity << SHIFTS[i];
        }
        return mean;
    }
}
