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
package com.b3dgs.snowcracy.townview;

import java.util.List;

import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.snowcracy.numeric.Pause;

/**
 * All the pictures of the town at the size they are drawn, under the snow of a day: one for the things and one for the
 * ground.
 */
final class TownSheet
{
    /** The amounts of snow: 0 for none, this one for all of it. */
    static final int SNOWS = 6;
    /** The columns of cells in the ground. */
    static final int COLUMNS = 8;
    /** The rows of cells in the ground. */
    static final int ROWS = 3;
    /** The width of the picture of the things, in cells. */
    private static final int ATLAS = 10;
    /** The first picture of what lives there. */
    private static final int FIRST_LIFE = TownPictures.COUNT * 2;

    /** The width of a cell, in pixels. */
    private final int cell;
    /** The amount of snow. */
    private final int snow;
    /** The ground. */
    private final PixelBuffer ground;
    /** The things, with their lights after each, then what lives there. */
    private final Region[] regions = new Region[FIRST_LIFE + LifePictures.COUNT];
    /** What lives there, with its place on the ground. */
    private final List<LifePictures.Frame> life;
    /** The width of the picture of the things, in pixels. */
    private final int width;
    /** The height of the picture of the things, in pixels. */
    private final int height;
    /** The picture of the things. */
    private final int[] pixels;

    /**
     * Make the pictures.
     * 
     * @param pictures The files.
     * @param cell The width of a cell, in pixels, a multiple of 4.
     * @param snow The amount of snow, from 0 to {@link #SNOWS}.
     * @param pause Stops for a moment from time to time.
     */
    TownSheet(TownPictures pictures, int cell, int snow, Pause pause)
    {
        super();
        this.cell = cell;
        this.snow = snow;
        ground = createGround(pictures, pause);
        life = pictures.getLife().get(cell, pause);
        final Bitmap[] things = new Bitmap[regions.length];
        width = ATLAS * cell;
        int x = 0;
        int y = 0;
        int row = 0;
        for (int i = 0; i < things.length; i++)
        {
            things[i] = i < FIRST_LIFE ? create(pictures, i, pause) : life.get(i - FIRST_LIFE).picture();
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
     * Create the picture of a thing or of its lights.
     * 
     * @param pictures The files.
     * @param index The index of the thing twice, 1 more for the lights.
     * @param pause Stops for a moment from time to time.
     * @return The picture, <code>null</code> for the lights of what has none.
     */
    private Bitmap create(TownPictures pictures, int index, Pause pause)
    {
        final int thing = index / 2;
        final Bitmap picture;
        if (index % 2 != 0)
        {
            final Bitmap lights = pictures.getLights(thing);
            picture = lights == null ? null : resize(lights, pause);
        }
        else if (snow == 0 || snow == SNOWS)
        {
            picture = resize(pictures.get(thing, snow > 0), pause);
        }
        else
        {
            final Bitmap covered = resize(pictures.get(thing, true), pause);
            picture = resize(pictures.get(thing, false), pause).mix(covered, (double) snow / SNOWS, pause);
        }
        return picture;
    }

    /**
     * Give a picture its size.
     * 
     * @param picture The picture.
     * @param pause Stops for a moment from time to time.
     * @return The picture at the size it is drawn.
     */
    private Bitmap resize(Bitmap picture, Pause pause)
    {
        return picture.resize(picture.getWidth() * cell / TownCamera.FULL,
                              (int) Math.round((double) picture.getHeight() * cell / TownCamera.FULL),
                              pause);
    }

    /**
     * Copy a thing in the picture.
     * 
     * @param thing The thing.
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
     * Create the ground: each cell is cut in a diamond that leaves no hole beside the others.
     * 
     * @param pictures The files.
     * @param pause Stops for a moment from time to time.
     * @return The picture.
     */
    private PixelBuffer createGround(TownPictures pictures, Pause pause)
    {
        final int high = cell / 2;
        final PixelBuffer buffer = new PixelBuffer(COLUMNS * cell, ROWS * high);
        for (int i = 0; i < COLUMNS * ROWS; i++)
        {
            final Bitmap bare = getTile(pictures.getGround(false), i, pause);
            final Bitmap mixed = bare.mix(getTile(pictures.getGround(true), i, pause), (double) snow / SNOWS, pause);
            for (int p = 0; p < cell * high; p++)
            {
                final int x = p % cell;
                final int y = p / cell;
                final int far = Math.abs(2 * x + 1 - cell) + 2 * Math.abs(2 * y + 1 - high);
                buffer.setPixel(i % COLUMNS * cell + x, i / COLUMNS * high + y, far < cell ? mixed.getPixels()[p] : 0);
            }
        }
        return buffer;
    }

    /**
     * Get a cell of the ground at its size.
     * 
     * @param file The ground.
     * @param index The index of the cell.
     * @param pause Stops for a moment from time to time.
     * @return The cell.
     */
    private Bitmap getTile(Bitmap file, int index, Pause pause)
    {
        final int wide = TownCamera.FULL;
        final int high = TownCamera.FULL / 2;
        return file.cut(index % COLUMNS * wide, index / COLUMNS * high, wide, high).resize(cell, cell / 2, pause);
    }

    /**
     * Get the width of a cell.
     * 
     * @return The width, in pixels.
     */
    int getCell()
    {
        return cell;
    }

    /**
     * Get the amount of snow.
     * 
     * @return The amount, from 0 to {@link #SNOWS}.
     */
    int getSnow()
    {
        return snow;
    }

    /**
     * Get the ground.
     * 
     * @return The picture of its cells.
     */
    PixelBuffer getGround()
    {
        return ground;
    }

    /**
     * Get where a thing is.
     * 
     * @param index Its index.
     * @return Its place in the picture.
     */
    Region getThing(int index)
    {
        return regions[index * 2];
    }

    /**
     * Get where the lights of a thing are.
     * 
     * @param index Its index.
     * @return Their place in the picture, <code>null</code> without any light.
     */
    Region getLights(int index)
    {
        return regions[index * 2 + 1];
    }

    /**
     * Get where a picture of what lives there is.
     * 
     * @param index Its index in {@link LifePictures}.
     * @return Its place in the picture.
     */
    Region getFrame(int index)
    {
        return regions[FIRST_LIFE + index];
    }

    /**
     * Get where a picture of what lives there starts.
     * 
     * @param index Its index in {@link LifePictures}.
     * @return The columns from its place on the ground, in pixels.
     */
    int getLeft(int index)
    {
        return life.get(index).left();
    }

    /**
     * Get where a picture of what lives there starts.
     * 
     * @param index Its index in {@link LifePictures}.
     * @return The lines from its place on the ground, in pixels.
     */
    int getTop(int index)
    {
        return life.get(index).top();
    }

    /**
     * Get the width of the picture of the things.
     * 
     * @return The width, in pixels.
     */
    int getWidth()
    {
        return width;
    }

    /**
     * Get the height of the picture of the things.
     * 
     * @return The height, in pixels.
     */
    int getHeight()
    {
        return height;
    }

    /**
     * Get the picture of the things.
     * 
     * @return The colors, row by row.
     */
    int[] getPixels()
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
    record Region(int x, int y, int width, int height)
    {
        // Values only.
    }
}
