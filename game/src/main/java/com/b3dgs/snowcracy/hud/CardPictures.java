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

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.PngDecoder;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.numeric.PausedStream;

/**
 * The picture of a card, in the size it is shown at: only the one shown is kept.
 */
final class CardPictures
{
    /** The bits of a channel of a color. */
    private static final int CHANNEL = 0xFF;
    /** The place of each channel in a color, but the opacity. */
    private static final int[] SHIFTS =
    {
        16, 8, 0
    };
    /** An opaque color without light. */
    private static final int OPAQUE = 0xFF000000;

    /** The game resources. */
    private final Resources resources;
    /** The textures of the renderer. */
    private final TextureStore textures;
    /** The file shown, <code>null</code> before the first one. */
    private ResourceKey file;
    /** The texture, <code>null</code> before the first one. */
    private Integer texture;
    /** The width, in pixels. */
    private int width;
    /** The height, in pixels. */
    private int height;

    /**
     * Create the pictures.
     * 
     * @param resources The game resources.
     * @param textures The textures of the renderer.
     */
    CardPictures(Resources resources, TextureStore textures)
    {
        super();
        this.resources = resources;
        this.textures = textures;
    }

    /**
     * Read a picture.
     * 
     * @param resources The game resources.
     * @param key Its file.
     * @return The picture.
     * @throws UncheckedIOException If it cannot be read.
     */
    static PixelBuffer read(Resources resources, ResourceKey key)
    {
        return read(resources, key, Pause.NONE);
    }

    /**
     * Read a picture on a loading worker.
     * 
     * @param resources The game resources.
     * @param key The file.
     * @param pause The pauses.
     * @return The picture.
     * @throws UncheckedIOException If it cannot be read.
     */
    static PixelBuffer read(Resources resources, ResourceKey key, Pause pause)
    {
        try (InputStream input = new PausedStream(resources.open(key), pause))
        {
            return new PngDecoder().decode(input);
        }
        catch (final IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
    }

    /**
     * Get a picture in a smaller size: each pixel is the mean of those it covers.
     * 
     * @param picture The picture.
     * @param width The width, in pixels.
     * @param height The height, in pixels.
     * @return The pixels, row by row, opaque.
     */
    static int[] resize(PixelBuffer picture, int width, int height)
    {
        final int[] pixels = new int[width * height];
        for (int y = 0; y < height; y++)
        {
            final int top = y * picture.getHeight() / height;
            final int bottom = Math.max(top + 1, (y + 1) * picture.getHeight() / height);
            for (int x = 0; x < width; x++)
            {
                final int left = x * picture.getWidth() / width;
                final int right = Math.max(left + 1, (x + 1) * picture.getWidth() / width);
                pixels[y * width + x] = getMean(picture, left, top, right, bottom);
            }
        }
        return pixels;
    }

    /**
     * Get the mean color of a part of a picture.
     * 
     * @param picture The picture.
     * @param left The first column.
     * @param top The first line.
     * @param right The column after the last one.
     * @param bottom The line after the last one.
     * @return The color, opaque.
     */
    private static int getMean(PixelBuffer picture, int left, int top, int right, int bottom)
    {
        final int count = (right - left) * (bottom - top);
        int color = OPAQUE;
        for (final int shift : SHIFTS)
        {
            int sum = 0;
            for (int i = 0; i < count; i++)
            {
                final int x = left + i % (right - left);
                final int y = top + i / (right - left);
                sum += picture.getPixel(x, y) >> shift & CHANNEL;
            }
            color |= (sum + count / 2) / count << shift;
        }
        return color;
    }

    /**
     * Show a picture.
     * 
     * @param shown Its file.
     * @param wide The width, in pixels.
     */
    void show(ResourceKey shown, int wide)
    {
        if (!shown.equals(file) || wide != width)
        {
            close();
            final PixelBuffer picture = read(resources, shown);
            width = wide;
            height = (int) Math.round((double) wide * picture.getHeight() / picture.getWidth());
            texture = Integer.valueOf(textures.create(width, height, resize(picture, width, height)));
            file = shown;
        }
    }

    /**
     * Get the height.
     * 
     * @return The height, in pixels.
     */
    int getHeight()
    {
        return height;
    }

    /**
     * Draw the picture.
     * 
     * @param commands The frame.
     * @param x The first column, in pixels.
     * @param y The first line, in pixels.
     */
    void draw(CommandBuffer commands, float x, float y)
    {
        if (texture != null)
        {
            commands.add(texture.intValue(), 0, 0, width, height).position(x, y);
        }
    }

    /**
     * Release the texture.
     */
    void close()
    {
        if (texture != null)
        {
            textures.release(texture.intValue());
            texture = null;
            file = null;
        }
    }
}
