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

/**
 * Pictures side by side in a single one, for a single texture.
 */
public final class Atlas
{
    /** Where each picture is, <code>null</code> where there is none. */
    private final Region[] regions;
    /** The width, in pixels. */
    private final int width;
    /** The height, in pixels. */
    private final int height;
    /** The colors, row by row. */
    private final int[] pixels;

    /**
     * Put the pictures in rows.
     * 
     * @param width The width of a row, in pixels, not less than the one of any picture.
     * @param things The pictures, <code>null</code> for none.
     */
    public Atlas(int width, Bitmap... things)
    {
        super();
        this.width = width;
        regions = new Region[things.length];
        int x = 0;
        int y = 0;
        int row = 0;
        for (int i = 0; i < things.length; i++)
        {
            if (things[i] != null)
            {
                if (x + things[i].getWidth() > width)
                {
                    x = 0;
                    y += row;
                    row = 0;
                }
                regions[i] = new Region(x, y, things[i].getWidth(), things[i].getHeight());
                x += things[i].getWidth();
                row = Math.max(row, things[i].getHeight());
            }
        }
        height = y + row;
        pixels = new int[width * height];
        for (int i = 0; i < things.length; i++)
        {
            if (things[i] != null)
            {
                copy(things[i], regions[i]);
            }
        }
    }

    /**
     * Copy a picture.
     * 
     * @param thing The picture.
     * @param place Its place.
     */
    private void copy(Bitmap thing, Region place)
    {
        for (int line = 0; line < place.height; line++)
        {
            final int start = (place.y + line) * width + place.x;
            System.arraycopy(thing.getPixels(), line * place.width, pixels, start, place.width);
        }
    }

    /**
     * Get the place of a picture.
     * 
     * @param index Its index.
     * @return The place, <code>null</code> if there is no such picture.
     */
    public Region get(int index)
    {
        return regions[index];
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
     * A part of the picture, in pixels.
     * 
     * @param x The first column.
     * @param y The first line.
     * @param width The width.
     * @param height The height.
     */
    public record Region(int x, int y, int width, int height)
    {
        // Values only.
    }
}
