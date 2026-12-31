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
package com.b3dgs.snowcracy.parkview;

import com.b3dgs.snowcracy.isometric.Atlas;
import com.b3dgs.snowcracy.isometric.Bitmap;
import com.b3dgs.snowcracy.numeric.Pause;

/**
 * The pictures of the snowpark in the size they are drawn and with the snow of the day, in a single one.
 */
final class ParkSheet
{
    /** The amounts of snow there are pictures for, without the bare ground. */
    static final int SNOWS = 6;
    /** The cells of the ground. */
    static final int GROUNDS = 8;
    /** The pictures of a rider. */
    static final int POSES = 20;
    /** The outfits of the riders. */
    static final int LOOKS = 8;
    /** The size of the picture of a rider in the file, in pixels. */
    static final int RIDER = 64;
    /** The height of the picture of a cell of the ground, in parts of its width. */
    static final int HIGH = 5;
    /** The width of the picture, in cells. */
    private static final int WIDTH = 16;
    /** The number of things. */
    private static final int THINGS = Decor.values().length;
    /** The index of the shadow. */
    private static final int SHADOW = THINGS + GROUNDS;
    /** The index of the first rider. */
    private static final int RIDERS = SHADOW + 1;
    /** The number of pictures. */
    private static final int COUNT = RIDERS + POSES * LOOKS;

    /** The width of a cell, in pixels. */
    private final int cell;
    /** The amount of snow. */
    private final int snow;
    /** The pictures. */
    private final Atlas atlas;

    /**
     * Make the pictures.
     * 
     * @param pictures The files.
     * @param cell The width of a cell, in pixels, a multiple of {@link ParkCamera#STEP}.
     * @param snow The amount of snow, from 0 to {@link #SNOWS}.
     * @param pause Stops for a moment from time to time.
     */
    ParkSheet(ParkPictures pictures, int cell, int snow, Pause pause)
    {
        super();
        this.cell = cell;
        this.snow = snow;
        final Bitmap[] all = new Bitmap[COUNT];
        for (int i = 0; i < THINGS; i++)
        {
            all[i] = snow == 0 || snow == SNOWS
                            ? resize(pictures.get(i, snow > 0), pause)
                            : mix(pictures.get(i, false), pictures.get(i, true), pause);
        }
        for (int i = 0; i < GROUNDS; i++)
        {
            all[THINGS + i] = cut(mix(getGround(pictures, i, false), getGround(pictures, i, true), pause));
        }
        all[SHADOW] = resize(pictures.getShadow(), pause);
        for (int i = 0; i < POSES * LOOKS; i++)
        {
            final Bitmap rider = pictures.getRiders().cut(i % POSES * RIDER, i / POSES * RIDER, RIDER, RIDER);
            all[RIDERS + i] = resize(rider, pause);
        }
        atlas = new Atlas(WIDTH * cell, all);
    }

    /**
     * Get a cell of the ground.
     * 
     * @param pictures The files.
     * @param index The index of the cell.
     * @param covered Whether it is in the snow.
     * @return The picture, over its whole rectangle.
     */
    private static Bitmap getGround(ParkPictures pictures, int index, boolean covered)
    {
        final int high = ParkCamera.FULL * HIGH / ParkCamera.STEP;
        return pictures.getGround(covered).cut(index * ParkCamera.FULL, 0, ParkCamera.FULL, high);
    }

    /**
     * Mix two pictures for the snow of the day.
     * 
     * @param bare The one in the grass.
     * @param covered The one in the snow.
     * @param pause Stops for a moment from time to time.
     * @return The mix, in the size it is drawn.
     */
    private Bitmap mix(Bitmap bare, Bitmap covered, Pause pause)
    {
        return resize(bare, pause).mix(resize(covered, pause), (double) snow / SNOWS, pause);
    }

    /**
     * Get a picture in the size it is drawn.
     * 
     * @param picture The one of the file.
     * @param pause Stops for a moment from time to time.
     * @return The picture.
     */
    private Bitmap resize(Bitmap picture, Pause pause)
    {
        return picture.resize(picture.getWidth() * cell / ParkCamera.FULL,
                              picture.getHeight() * cell / ParkCamera.FULL,
                              pause);
    }

    /**
     * Cut a cell of the ground out of its rectangle: two cells side by side share no pixel and leave none.
     * 
     * @param tile The rectangle.
     * @return The cell.
     */
    private Bitmap cut(Bitmap tile)
    {
        final int[] pixels = tile.getPixels().clone();
        final int half = cell / 2;
        for (int i = 0; i < pixels.length; i++)
        {
            final int x = i % cell;
            final int y = i / cell;
            final int top = x < half ? getRow(half - x) : getColumn(x - half);
            final int bottom = x < half ? half / 2 + getColumn(x) : getColumn(half) + getRow(cell - x);
            if (y < top || y >= bottom)
            {
                pixels[i] = 0;
            }
        }
        return new Bitmap(cell, pixels);
    }

    /**
     * Get how far a side of a cell along the columns goes down.
     * 
     * @param x The columns from its start, in pixels.
     * @return The lines, in pixels.
     */
    private static int getColumn(int x)
    {
        return x * ParkCamera.COLUMN * 2 / ParkCamera.STEP;
    }

    /**
     * Get how far a side of a cell along the rows is from its end.
     * 
     * @param x The columns to its end, in pixels.
     * @return The lines, in pixels.
     */
    private static int getRow(int x)
    {
        return x * ParkCamera.ROW * 2 / ParkCamera.STEP;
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
     * Get the picture of a thing.
     * 
     * @param thing The thing.
     * @return Its place in the sheet.
     */
    Atlas.Region get(Decor thing)
    {
        return atlas.get(thing.ordinal());
    }

    /**
     * Get the picture of a cell of the ground.
     * 
     * @param index The index of the cell.
     * @return Its place in the sheet.
     */
    Atlas.Region getGround(int index)
    {
        return atlas.get(THINGS + index);
    }

    /**
     * Get the shadow of a rider.
     * 
     * @return Its place in the sheet.
     */
    Atlas.Region getShadow()
    {
        return atlas.get(SHADOW);
    }

    /**
     * Get the picture of a rider.
     * 
     * @param pose What the rider does.
     * @param look The outfit.
     * @return Its place in the sheet.
     */
    Atlas.Region getRider(int pose, int look)
    {
        return atlas.get(RIDERS + look * POSES + pose);
    }

    /**
     * Get all the pictures.
     * 
     * @return All of them, side by side.
     */
    Atlas getAtlas()
    {
        return atlas;
    }
}
