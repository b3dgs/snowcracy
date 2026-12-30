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
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.terrain.Fold;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * The view of a painted piste map: the front is seen almost from above, and the view tilts with the distance until the
 * far ranges stand up against the sky. It is the same at every size of the picture. Places are in sides of the area.
 * 
 * <p>
 * A part of the picture can be cut at another size, to look at it closer: columns and lines are then counted from the
 * corner of the part, and what is seen or hidden stays what it is on the whole picture.
 * </p>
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
    /** How much a smooth curve passes over the highest point, in meters. */
    private static final double OVERSHOOT = 100;

    /** The distance between two values of the rise of the ground, and what it is measured over. */
    private static final double RISE_STEP = 0.001;
    /** The rise of the lowest ground from front to back, in pixels of the drawn picture for a side of the area. */
    private static final double[] RISES = createRises();

    /**
     * Measure the rise of the lowest ground.
     * 
     * @return The rise at each step.
     */
    private static double[] createRises()
    {
        final double[] rises = new double[(int) (END / RISE_STEP) + 2];
        for (int i = 0; i < rises.length; i++)
        {
            rises[i] = (getLine(i * RISE_STEP) - getLine((i + 2) * RISE_STEP)) / (2 * RISE_STEP);
        }
        return rises;
    }

    /**
     * Get the line of the lowest ground on the drawn picture.
     * 
     * @param v The place from front to back.
     * @return The line, in pixels from the top.
     */
    private static double getLine(double v)
    {
        final double far = 0.15 * (1 - v / END);
        final double near = v < 1 ? 0.85 * Maths.pow(1 - v, 1.35) : 0;
        return 290 + (MODEL_HEIGHT - 304) * (near + far) * 1.075;
    }

    /** The ground. */
    private final Terrain terrain;
    /** The whole picture at its first size, <code>null</code> if it is this one. */
    private final Panorama source;
    /** The size of the picture against the first one. */
    private final double zoom;
    /** The width of the whole picture, in pixels. */
    private final double fullWidth;
    /** The height of the whole picture, in pixels. */
    private final double fullHeight;
    /** The first column of the part in the whole picture. */
    private final int left;
    /** The first line of the part in the whole picture. */
    private final int top;
    /** The width of the part, in pixels. */
    private final int width;
    /** The height of the part, in pixels. */
    private final int height;
    /** Pixels of the picture for one of the drawn picture, across. */
    private final double scaleX;
    /** Pixels of the picture for one of the drawn picture, down. */
    private final double scaleY;
    /** The depth seen at each pixel, row by row. */
    private final float[] depths;

    /**
     * Create the view of the whole picture.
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
        source = null;
        zoom = 1;
        fullWidth = width;
        fullHeight = height;
        left = 0;
        top = 0;
        scaleX = fullWidth / MODEL_WIDTH;
        scaleY = fullHeight / MODEL_HEIGHT;
        depths = new float[width * height];
        look();
    }

    /**
     * Create the view of a part of a picture.
     * 
     * @param whole The whole picture at its first size.
     * @param zoom The size of the picture the part is cut from, against the first one.
     * @param left The first column of the part.
     * @param top The first line of the part.
     * @param width The width of the part, in pixels.
     * @param height The height of the part, in pixels.
     */
    private Panorama(Panorama whole, double zoom, int left, int top, int width, int height)
    {
        super();
        source = whole;
        this.zoom = zoom;
        this.left = left;
        this.top = top;
        this.width = width;
        this.height = height;
        terrain = whole.terrain;
        fullWidth = whole.fullWidth * zoom;
        fullHeight = whole.fullHeight * zoom;
        scaleX = fullWidth / MODEL_WIDTH;
        scaleY = fullHeight / MODEL_HEIGHT;
        depths = new float[width * height];
        look();
    }

    /**
     * Cut a part of the picture at another size.
     * 
     * @param zoom The size of the picture the part is cut from, against this one.
     * @param left The first column of the part.
     * @param top The first line of the part.
     * @param width The width of the part, in pixels.
     * @param height The height of the part, in pixels.
     * @return The view of the part.
     */
    public Panorama cut(double zoom, int left, int top, int width, int height)
    {
        return new Panorama(getWhole(), zoom, left, top, width, height);
    }

    /**
     * Get the whole picture at its first size.
     * 
     * @return The whole picture, itself if it is not a part.
     */
    public Panorama getWhole()
    {
        return source == null ? this : source;
    }

    /**
     * Get the size of the picture against the first one.
     * 
     * @return The size, 1 if it is not cut from a larger picture.
     */
    public double getZoom()
    {
        return zoom;
    }

    /**
     * Get the ground.
     * 
     * @return The ground.
     */
    public Terrain getTerrain()
    {
        return terrain;
    }

    /**
     * Get the pauses of the computations on this view.
     * 
     * @return The pauses.
     */
    public Pause getPause()
    {
        return terrain.getPause();
    }

    /**
     * Get the first column of the part.
     * 
     * @return The column in the whole picture of this size.
     */
    public int getLeft()
    {
        return left;
    }

    /**
     * Get the first line of the part.
     * 
     * @return The line in the whole picture of this size.
     */
    public int getTop()
    {
        return top;
    }

    /**
     * Get the width of the whole picture of this size.
     * 
     * @return The width, in pixels.
     */
    public double getFullWidth()
    {
        return fullWidth;
    }

    /**
     * Get the height of the whole picture of this size.
     * 
     * @return The height, in pixels.
     */
    public double getFullHeight()
    {
        return fullHeight;
    }

    /**
     * Get the first column of the part on the whole map, where the pictures of its panels stand side by side.
     * 
     * @return The column, from the start of the first panel.
     */
    public double getMapLeft()
    {
        return left + terrain.getPanel() * fullWidth;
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
        return SCALE * scaleX / (1 + Fold.DEPTH * v);
    }

    /**
     * Get the height of a kilometer of altitude.
     * 
     * @param v The place from front to back.
     * @return The height, in pixels.
     */
    public double getLift(double v)
    {
        return SCALE * scaleY / (1 + Fold.DEPTH * v) * (v < 1 ? 1.12 : 1.12 - 0.32 * Maths.smooth(1, 2.4, v));
    }

    /**
     * Get the line of the lowest ground.
     * 
     * @param v The place from front to back.
     * @return The line, in pixels from the top.
     */
    public double getGround(double v)
    {
        return scaleY * getLine(v) - top;
    }

    /**
     * Get how fast the lowest ground rises on the picture towards the back.
     * 
     * @param v The place from front to back.
     * @return The lines, in pixels for a side of the area.
     */
    public double getRise(double v)
    {
        final double place = Maths.clamp(v / RISE_STEP, 0, RISES.length - 2.0);
        final int index = (int) place;
        return scaleY * Maths.mix(RISES[index], RISES[index + 1], place - index);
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
        return fullWidth / 2 + (u - 0.5) * KILOMETERS * getScale(v) - left;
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
        return getLine(v, getAltitude(u, v));
    }

    /**
     * Get the line of a place that is not on this ground.
     * 
     * @param v The place from front to back.
     * @param altitude Its altitude, in meters.
     * @return The line, in pixels.
     */
    public double getLine(double v, double altitude)
    {
        return getGround(v) - (altitude - terrain.getBase()) / 1000 * getLift(v);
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
        return 0.5 + (x + left - fullWidth / 2) / (getScale(v) * KILOMETERS);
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
        final Panorama whole = getWhole();
        final int x = (int) whole.getX(u, v);
        final int y = (int) whole.getY(u, v) + 1;
        final boolean inside = x >= 0 && x < whole.width && y >= 0 && y < whole.height;
        return inside && Math.abs(whole.depths[y * whole.width + x] - v) < 0.012;
    }

    /**
     * Get the altitude of a place, along smooth curves where the ground is seen closer than it was measured.
     * 
     * @param u The place from left to right.
     * @param v The place from front to back.
     * @return The altitude, in meters.
     */
    private double getAltitude(double u, double v)
    {
        return zoom > 1 ? terrain.getSmoothAltitude(u, v) : terrain.getAltitude(u, v);
    }

    /**
     * Look at the ground from the front to the back: each line hides what is lower behind it.
     */
    private void look()
    {
        Arrays.fill(depths, SKY);
        final int near = zoom > 1 ? NEAR_LINES * 2 : NEAR_LINES;
        final Line[] lines = new Line[near + FAR_LINES];
        final double rise = terrain.getHighest() - terrain.getBase() + OVERSHOOT;
        int first = 0;
        for (int i = 0; i < lines.length; i++)
        {
            final double v = i < near ? i / (double) near : 1 + (END - 1) * (i - near) / FAR_LINES;
            lines[i] = new Line(v, getScale(v) * KILOMETERS, getGround(v), getLift(v) / 1000);
            if (first == i - 1 && lines[i].ground - rise * lines[i].lift > height)
            {
                first = i;
            }
        }
        for (int x = 0; x < width; x++)
        {
            terrain.getPause().take();
            lookColumn(lines, first, x);
        }
    }

    /**
     * Look at the ground of a column.
     * 
     * @param lines The lines of the ground, from front to back.
     * @param first The first line that can be on the picture, or the one before it.
     * @param x The column.
     */
    private void lookColumn(Line[] lines, int first, int x)
    {
        final double bottom = fullHeight - top;
        int free = height;
        double previousV = lines[first].v;
        double previousY = bottom;
        for (int i = first; i < lines.length && free > 0; i++)
        {
            final Line line = lines[i];
            final double u = 0.5 + (x + left + 0.5 - fullWidth / 2) / line.scale;
            final double y = line.ground - (getAltitude(u, line.v) - terrain.getBase()) * line.lift;
            if (y < free)
            {
                final int end = Math.max(0, (int) Math.ceil(y));
                final double start = Math.min(previousY, bottom);
                for (int row = free - 1; row >= end; row--)
                {
                    final double share = start - y > 0.01 ? Maths.clamp((start - row) / (start - y), 0, 1) : 1;
                    depths[row * width + x] = (float) Maths.mix(previousV, line.v, share);
                }
                free = Math.min(free, end);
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
     * @param ground The line of the lowest ground on the picture.
     * @param lift The height of a meter, in pixels.
     */
    private record Line(double v, double scale, double ground, double lift)
    {
        // Values only.
    }
}
