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
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * Some stamps of ink from one picture, each in its own color, in the size they are shown at. The picture has only the
 * ink, as its opacity.
 */
final class StampPictures
{
    /** The bits of the opacity in a color. */
    private static final int ALPHA = 24;
    /** A color without its opacity. */
    private static final int RGB = 0xFFFFFF;
    /** The game resources. */
    private final Resources resources;
    /** The textures of the renderer. */
    private final TextureStore textures;
    /** The file. */
    private final ResourceKey file;
    /** The alpha of an opaque color. */
    private static final int OPAQUE = 255;

    /** The stamps in a row of the picture. */
    private final int columns;
    /** The rows. */
    private final int rows;
    /** The picture, <code>null</code> before it is shown. */
    private PixelBuffer picture;
    /** The textures of the stamps, <code>null</code> before they are shown. */
    private final Integer[] stamps;
    /** The color of each stamp. */
    private final int[] inks;
    /** The width of a stamp, in pixels. */
    private int width;
    /** The height of a stamp, in pixels. */
    private int height;

    /**
     * Create the stamps, without reading them.
     * 
     * @param resources The game resources.
     * @param textures The textures of the renderer.
     * @param name The name of the picture.
     * @param columns The stamps in a row of the picture.
     * @param rows The rows.
     */
    StampPictures(Resources resources, TextureStore textures, String name, int columns, int rows)
    {
        super();
        this.resources = resources;
        this.textures = textures;
        this.columns = columns;
        this.rows = rows;
        file = new ResourceKey("images/stamps/" + name + ".png");
        stamps = new Integer[columns * rows];
        inks = new int[columns * rows];
    }

    /**
     * Show a stamp, made again only when it changes.
     * 
     * @param index Its place in the picture, row by row.
     * @param ink Its color.
     * @param wide The width, in pixels.
     */
    void show(int index, int ink, int wide)
    {
        if (wide != width)
        {
            close();
            width = wide;
        }
        if (stamps[index] == null || inks[index] != ink)
        {
            if (picture == null)
            {
                picture = CardPictures.read(resources, file);
            }
            final int cellWidth = picture.getWidth() / columns;
            final int cellHeight = picture.getHeight() / rows;
            height = Math.max(1, width * cellHeight / cellWidth);
            release(index);
            stamps[index] = Integer.valueOf(textures.create(width, height, press(index, ink, cellWidth, cellHeight)));
            inks[index] = ink;
        }
    }

    /**
     * Press a stamp: each pixel has the mean of the ink it covers.
     * 
     * @param index Its place in the picture.
     * @param ink Its color.
     * @param cellWidth Its width in the picture.
     * @param cellHeight Its height in the picture.
     * @return The pixels.
     */
    private int[] press(int index, int ink, int cellWidth, int cellHeight)
    {
        final int left = index % columns * cellWidth;
        final int top = index / columns * cellHeight;
        final int[] pixels = new int[width * height];
        for (int i = 0; i < pixels.length; i++)
        {
            final int x = i % width;
            final int y = i / width;
            final int fromX = x * cellWidth / width;
            final int toX = Math.max(fromX + 1, (x + 1) * cellWidth / width);
            final int fromY = y * cellHeight / height;
            final int toY = Math.max(fromY + 1, (y + 1) * cellHeight / height);
            int sum = 0;
            for (int line = fromY; line < toY; line++)
            {
                sum += getInk(left + fromX, left + toX, top + line);
            }
            final int mean = sum / ((toX - fromX) * (toY - fromY));
            pixels[i] = mean * (ink >>> ALPHA) / OPAQUE << ALPHA | ink & RGB;
        }
        return pixels;
    }

    /**
     * Add the ink of a line of the picture.
     * 
     * @param from The first column.
     * @param to The column after the last one.
     * @param line The line.
     * @return The ink.
     */
    private int getInk(int from, int to, int line)
    {
        int ink = 0;
        for (int column = from; column < to; column++)
        {
            ink += picture.getPixel(column, line) >>> ALPHA;
        }
        return ink;
    }

    /**
     * Get the height of a stamp.
     * 
     * @return The height, in pixels.
     */
    int getHeight()
    {
        return height;
    }

    /**
     * Draw a stamp, if it is shown.
     * 
     * @param commands The frame.
     * @param index Its place in the picture.
     * @param x The first column, in pixels.
     * @param y The first line, in pixels.
     */
    void draw(CommandBuffer commands, int index, double x, double y)
    {
        if (stamps[index] != null)
        {
            commands.add(stamps[index].intValue(), 0, 0, width, height).position((float) x, (float) y);
        }
    }

    /**
     * Release the texture of a stamp.
     * 
     * @param index Its place in the picture.
     */
    private void release(int index)
    {
        if (stamps[index] != null)
        {
            textures.release(stamps[index].intValue());
            stamps[index] = null;
        }
    }

    /**
     * Release the textures.
     */
    void close()
    {
        for (int i = 0; i < stamps.length; i++)
        {
            release(i);
        }
    }
}
