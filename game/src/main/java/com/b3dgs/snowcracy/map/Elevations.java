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
package com.b3dgs.snowcracy.map;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * How high and how far the ground seen on the picture is, measured every few pixels.
 */
public final class Elevations
{
    /** The most columns. */
    private static final int MOST = 960;
    /** The depth of the farthest ground, in sides of the area. */
    private static final double FARTHEST = 3.2;
    /** Half of the distance over which a slope is measured, in sides of the area. */
    private static final double REACH = 0.003;
    /** The value of a channel for a direction without this part. */
    private static final double HALF = 0.5;
    /** The largest value of a channel of a color. */
    private static final int CHANNEL = 255;
    /** An opaque color without light. */
    private static final int OPAQUE = 0xFF000000;
    /** The place of the red in a color. */
    private static final int RED = 16;
    /** The place of the green in a color. */
    private static final int GREEN = 8;

    /** The pixels of the picture between two places. */
    private final int step;
    /** The width of the picture, in pixels. */
    private final int pictureWidth;
    /** The number of columns. */
    private final int width;
    /** The number of lines. */
    private final int height;
    /** The lowest altitude, in meters. */
    private final double base;
    /** The highest altitude over the lowest one, in meters. */
    private final double rise;
    /** The height in red, the depth in green and the sky in blue, row by row, half transparent beside a ridge. */
    private final int[] places;
    /** Where the ground looks at, row by row. */
    private final int[] slopes;

    /**
     * Measure the ground.
     * 
     * @param panorama The view.
     * @param terrain The ground.
     */
    Elevations(Panorama panorama, Terrain terrain)
    {
        super();
        step = (panorama.getWidth() + MOST - 1) / MOST;
        pictureWidth = panorama.getWidth();
        width = (panorama.getWidth() + step - 1) / step;
        height = (panorama.getHeight() + step - 1) / step;
        base = terrain.getBase();
        rise = terrain.getMapRise();
        places = new int[width * height];
        slopes = new int[places.length];
        for (int y = 0; y < height; y++)
        {
            terrain.getPause().take();
            for (int x = 0; x < width; x++)
            {
                places[y * width + x] = measure(panorama, terrain, x * step, y * step);
                slopes[y * width + x] = turn(panorama, terrain, x * step, y * step);
            }
        }
        new Ridges(places, width).mark(terrain.getPause());
    }

    /**
     * Measure a place.
     * 
     * @param panorama The view.
     * @param terrain The ground.
     * @param x The column of the picture.
     * @param y The line of the picture.
     * @return The place as a color.
     */
    private int measure(Panorama panorama, Terrain terrain, int x, int y)
    {
        final double v = panorama.getDepth(y * panorama.getWidth() + x);
        if (v < 0)
        {
            return OPAQUE | CHANNEL << RED | CHANNEL << GREEN | CHANNEL;
        }
        final double altitude = terrain.getAltitude(panorama.getU(x, v), v);
        return OPAQUE | toChannel((altitude - base) / rise) << RED | toChannel(v / FARTHEST) << GREEN;
    }

    /**
     * Measure where the ground of a place looks at.
     * 
     * @param panorama The view.
     * @param terrain The ground.
     * @param x The column of the picture.
     * @param y The line of the picture.
     * @return The direction as a color: its part to the right in red, away from the viewer in green, half for none.
     */
    private static int turn(Panorama panorama, Terrain terrain, int x, int y)
    {
        final double v = Math.max(0, panorama.getDepth(y * panorama.getWidth() + x));
        final double u = panorama.getU(x, v);
        final double length = 2 * REACH * Terrain.SIZE;
        final double left = terrain.getSmoothAltitude(u - REACH, v);
        final double front = terrain.getSmoothAltitude(u, v - REACH);
        final double right = (terrain.getSmoothAltitude(u + REACH, v) - left) / length;
        final double away = (terrain.getSmoothAltitude(u, v + REACH) - front) / length;
        final double size = 2 * Math.sqrt(1 + right * right + away * away);
        return OPAQUE | toChannel(HALF - right / size) << RED | toChannel(HALF - away / size) << GREEN;
    }

    /**
     * Get the level of a channel.
     * 
     * @param share The share, brought back from 0 to 1.
     * @return The level.
     */
    private static int toChannel(double share)
    {
        return (int) Math.round(Maths.clamp(share, 0, 1) * CHANNEL);
    }

    /**
     * Get the pixels of the picture between two places.
     * 
     * @return The pixels.
     */
    public int getStep()
    {
        return step;
    }

    /**
     * Get how much the heights are stretched from left to right to end with the picture, where another one can go on.
     * 
     * @return The factor, 1 when the picture is a whole number of steps wide.
     */
    public double getStretch()
    {
        return pictureWidth / (double) (width * step);
    }

    /**
     * Get the number of columns.
     * 
     * @return The columns.
     */
    public int getWidth()
    {
        return width;
    }

    /**
     * Get the number of lines.
     * 
     * @return The lines.
     */
    public int getHeight()
    {
        return height;
    }

    /**
     * Get the places as a picture: the height over the lowest ground in red, 1 for the highest one, the depth in green
     * and the sky in blue.
     * 
     * @return The pixels, row by row, opaque but half transparent beside a ridge the wind can take snow
     *         from. They are not a copy, and must not be changed.
     */
    public int[] getPixels()
    {
        return places;
    }

    /**
     * Get where the ground of the places looks at as a picture: the part of the direction to the right in red, the part
     * away from the viewer in green, 0 for -1 and 1 for 1.
     * 
     * @return The pixels, row by row, opaque. They are not a copy, and must not be changed.
     */
    public int[] getSlopes()
    {
        return slopes;
    }

    /**
     * Tell whether a point is on the picture.
     * 
     * @param x The column, in pixels of the picture.
     * @param y The line, in pixels of the picture.
     * @return <code>false</code> if it is beside it.
     */
    public boolean contains(double x, double y)
    {
        return x >= 0 && y >= 0 && x < (double) width * step && y < (double) height * step;
    }

    /**
     * Get the altitude of the lowest ground the heights tell.
     * 
     * @return The altitude, in meters.
     */
    public double getBase()
    {
        return base;
    }

    /**
     * Get the altitude of the highest ground the heights tell.
     * 
     * @return The altitude, in meters.
     */
    public double getTop()
    {
        return base + rise;
    }

    /**
     * Get the altitude of the ground seen at a point, the one of the highest ground in the sky.
     * 
     * @param x The column, in pixels of the picture.
     * @param y The line, in pixels of the picture.
     * @return The altitude, in meters.
     */
    public double getAltitude(double x, double y)
    {
        final int place = places[(int) y / step * width + (int) x / step];
        return base + (place >> RED & CHANNEL) * rise / CHANNEL;
    }
}
