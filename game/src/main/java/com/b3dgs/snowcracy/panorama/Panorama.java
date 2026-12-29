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
package com.b3dgs.snowcracy.panorama;

import java.util.Arrays;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * The view of a painted piste map: the front is seen almost from above, and the view tilts with the distance until the
 * far ranges stand up against the sky. It is the same at every size of the picture. Places are in sides of the area.
 */
public final class Panorama
{
    // CHECKSTYLE OFF: MagicNumber (weights of the view, each read once in the formula it belongs to)

    /** The width of the picture the view was drawn for, in pixels. */
    public static final int MODEL_WIDTH = 1920;
    /** The height of the picture the view was drawn for, in pixels. */
    public static final int MODEL_HEIGHT = 1200;
    /** The depth of a pixel of the sky. */
    public static final float SKY = -1;
    /** The depth where the picture ends, in sides of the area. */
    private static final double END = 3.2;
    /** Kilometers of a side of the area. */
    private static final double KILOMETERS = Terrain.SIZE / 1000;
    /** Pixels of a kilometer at the front of the drawn picture. */
    private static final double SCALE = 284;
    /** Lines of the ground read in the area. */
    private static final int NEAR_LINES = 940;
    /** Lines of the ground read behind the area. */
    private static final int FAR_LINES = 760;

    /** The ground. */
    private final Terrain terrain;
    /** The width of the picture, in pixels. */
    private final int width;
    /** The height of the picture, in pixels. */
    private final int height;
    /** Pixels of the picture for one of the drawn picture, across. */
    private final double scaleX;
    /** Pixels of the picture for one of the drawn picture, down. */
    private final double scaleY;
    /** The depth seen at each pixel, row by row. */
    private final float[] depths;

    /**
     * Create the view.
     * 
     * @param terrain The ground.
     * @param width The width of the picture, in pixels.
     * @param height The height of the picture, in pixels.
     */
    public Panorama(Terrain terrain, int width, int height)
    {
        super();
        this.terrain = terrain;
        this.width = width;
        this.height = height;
        scaleX = width / (double) MODEL_WIDTH;
        scaleY = height / (double) MODEL_HEIGHT;
        depths = new float[width * height];
        look();
    }

    /**
     * Get the width of the picture.
     * 
     * @return The width, in pixels.
     */
    public int getWidth()
    {
        return width;
    }

    /**
     * Get the height of the picture.
     * 
     * @return The height, in pixels.
     */
    public int getHeight()
    {
        return height;
    }

    /**
     * Get the size of the picture against the one the view was drawn for.
     * 
     * @return The pixels of the picture for one of the drawn picture.
     */
    public double getSize()
    {
        return Math.min(scaleX, scaleY);
    }

    /**
     * Get the depth seen at a pixel.
     * 
     * @param index The index of the pixel, row by row.
     * @return The place from front to back, up to 1 in the area, or {@link #SKY}.
     */
    public float getDepth(int index)
    {
        return depths[index];
    }

    /**
     * Get the width of a kilometer.
     * 
     * @param v The place from front to back.
     * @return The width, in pixels.
     */
    public double getScale(double v)
    {
        return SCALE * scaleX / (1 + 0.42 * v);
    }

    /**
     * Get the height of a kilometer of altitude.
     * 
     * @param v The place from front to back.
     * @return The height, in pixels.
     */
    public double getLift(double v)
    {
        return SCALE * scaleY / (1 + 0.42 * v) * (v < 1 ? 1.12 : 1.12 - 0.32 * Maths.smooth(1, 2.4, v));
    }

    /**
     * Get the line of the lowest ground.
     * 
     * @param v The place from front to back.
     * @return The line, in pixels from the top.
     */
    public double getGround(double v)
    {
        final double far = 0.15 * (1 - v / END);
        final double near = v < 1 ? 0.85 * Maths.pow(1 - v, 1.35) : 0;
        return scaleY * (290 + (MODEL_HEIGHT - 304) * (near + far) * 1.075);
    }

    /**
     * Get the column of a place.
     * 
     * @param u The place from left to right.
     * @param v The place from front to back.
     * @return The column, in pixels from the left.
     */
    public double getX(double u, double v)
    {
        return width / 2.0 + (u - 0.5) * KILOMETERS * getScale(v);
    }

    /**
     * Get the line of a place of the ground.
     * 
     * @param u The place from left to right.
     * @param v The place from front to back.
     * @return The line, in pixels from the top.
     */
    public double getY(double u, double v)
    {
        return getGround(v) - (terrain.getAltitude(u, v) - terrain.getBase()) / 1000 * getLift(v);
    }

    /**
     * Get the place seen at a column.
     * 
     * @param x The column, in pixels from the left.
     * @param v The place from front to back.
     * @return The place from left to right.
     */
    public double getU(double x, double v)
    {
        return 0.5 + (x - width / 2.0) / (getScale(v) * KILOMETERS);
    }

    /**
     * Tell whether a place is seen, not hidden by the relief in front of it.
     * 
     * @param u The place from left to right.
     * @param v The place from front to back.
     * @return <code>true</code> if it is seen.
     */
    public boolean isVisible(double u, double v)
    {
        final int x = (int) getX(u, v);
        final int y = (int) getY(u, v) + 1;
        final boolean inside = x >= 0 && x < width && y >= 0 && y < height;
        return inside && Math.abs(depths[y * width + x] - v) < 0.012;
    }

    /**
     * Look at the ground from the front to the back: each line hides what is lower behind it.
     */
    private void look()
    {
        Arrays.fill(depths, SKY);
        final Line[] lines = new Line[NEAR_LINES + FAR_LINES];
        for (int i = 0; i < lines.length; i++)
        {
            final double v = i < NEAR_LINES ? i / (double) NEAR_LINES
                                            : 1 + (END - 1) * (i - NEAR_LINES) / FAR_LINES;
            lines[i] = new Line(v, getScale(v) * KILOMETERS, getGround(v), getLift(v) / 1000);
        }
        for (int x = 0; x < width; x++)
        {
            terrain.getPause().take();
            lookColumn(lines, x);
        }
    }

    /**
     * Look at the ground of a column.
     * 
     * @param lines The lines of the ground.
     * @param x The column.
     */
    private void lookColumn(Line[] lines, int x)
    {
        int top = height;
        double previousV = 0;
        double previousY = height;
        for (final Line line : lines)
        {
            final double u = 0.5 + (x + 0.5 - width / 2.0) / line.scale;
            final double y = line.ground - (terrain.getAltitude(u, line.v) - terrain.getBase()) * line.lift;
            if (y < top)
            {
                final int end = Math.max(0, (int) Math.ceil(y));
                final double start = Math.min(previousY, height);
                for (int row = top - 1; row >= end; row--)
                {
                    final double share = start - y > 0.01 ? Maths.clamp((start - row) / (start - y), 0, 1) : 1;
                    depths[row * width + x] = (float) Maths.mix(previousV, line.v, share);
                }
                top = Math.min(top, end);
            }
            previousV = line.v;
            previousY = y;
        }
    }

    /**
     * A line of the ground, from left to right.
     * 
     * @param v Its place from front to back.
     * @param scale The width of a side of the area, in pixels.
     * @param ground The line of the lowest ground, in pixels from the top.
     * @param lift The height of a meter of altitude, in pixels.
     */
    private record Line(double v, double scale, double ground, double lift)
    {
        // Values only.
    }
}
