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
package com.b3dgs.snowcracy.painting;

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * The pixels of the picture, with the shapes drawn on them. The edges of the shapes are smooth.
 */
final class Canvas
{
    /** The middle of a pixel. */
    private static final double HALF = 0.5;
    /** From how much of a pixel is painted nothing is seen under it. */
    private static final double SOLID = 0.9;

    /** The width, in pixels. */
    private final int width;
    /** The height, in pixels. */
    private final int height;
    /** The pixels, row by row. */
    private final int[] pixels;
    /** The snow the pixels show. */
    private final SnowCover cover;
    /** The color of the shadows. */
    private final int shadow;
    /** The altitude of what is drawn, in meters, not a number while it is a part of the ground. */
    private double altitude = Double.NaN;
    /** How much the way being drawn covers each pixel, <code>null</code> before the first one. */
    private float[] covers;
    /** The first line it covers. */
    private int first;
    /** The last line it covers. */
    private int last = -1;
    /** Mixes the colors. */
    private final Tone tone = new Tone();
    /** The color put on a pixel. */
    private final Tone paint = new Tone();

    /**
     * Create a canvas.
     * 
     * @param width The width, in pixels.
     * @param height The height, in pixels.
     * @param cover The snow the pixels show.
     * @param shadow The color of the shadows.
     */
    Canvas(int width, int height, SnowCover cover, int shadow)
    {
        this(width, new int[width * height], cover, shadow);
    }

    /**
     * Create a canvas over a picture.
     * 
     * @param width The width, in pixels.
     * @param pixels The pixels, row by row: they are painted over.
     * @param cover The snow the pixels show.
     * @param shadow The color of the shadows.
     */
    Canvas(int width, int[] pixels, SnowCover cover, int shadow)
    {
        super();
        this.width = width;
        height = pixels.length / width;
        this.cover = cover;
        this.shadow = shadow;
        this.pixels = pixels;
    }

    /**
     * Take the altitude of what is drawn from now on: it has its own snow, whatever the ground behind it.
     * 
     * @param meters The altitude, in meters.
     */
    void setAltitude(double meters)
    {
        altitude = meters;
    }

    /**
     * Get the color of the shadows.
     * 
     * @return The color.
     */
    int getShadow()
    {
        return shadow;
    }

    /**
     * Get the pixels.
     * 
     * @return The pixels themselves, row by row, opaque.
     */
    int[] getPixels()
    {
        return pixels;
    }

    /**
     * Tell whether a pixel is on the picture.
     * 
     * @param x The column.
     * @param y The line.
     * @return <code>true</code> if it is.
     */
    boolean isInside(int x, int y)
    {
        return x >= 0 && x < width && y >= 0 && y < height;
    }

    /**
     * Paint over a pixel.
     * 
     * @param x The column.
     * @param y The line.
     * @param color The color.
     * @param share How much of the pixel is painted, from 0 to 1.
     */
    void blend(int x, int y, int color, double share)
    {
        blend(x, y, paint.set(color), share);
    }

    /**
     * Paint over a pixel with a color finer than a pixel can hold.
     * 
     * @param x The column.
     * @param y The line.
     * @param color The color.
     * @param share How much of the pixel is painted, from 0 to 1.
     */
    void blend(int x, int y, Tone color, double share)
    {
        if (isInside(x, y) && share > 0)
        {
            final int index = y * width + x;
            pixels[index] = tone.set(pixels[index]).mix(color, Math.min(1, share)).getColor();
            if (share > SOLID && !Double.isNaN(altitude))
            {
                cover.setFlat(index, altitude);
            }
        }
    }

    /**
     * Tell that some of a tree was painted on a pixel: its snow is not the one of the ground.
     * 
     * @param x The column.
     * @param y The line.
     * @param share How much of the pixel it hides, from 0 to 1.
     * @param hold The snow from which it is white, from 0 to 1.
     */
    void addTree(int x, int y, double share, double hold)
    {
        if (isInside(x, y) && share > 0)
        {
            cover.addTree(y * width + x, share, hold);
        }
    }

    /**
     * Draw a line with round ends.
     * 
     * @param x0 The column of its start.
     * @param y0 The line of its start.
     * @param x1 The column of its end.
     * @param y1 The line of its end.
     * @param thickness Its width, in pixels.
     * @param color The color.
     * @param share How much it covers what is under it, from 0 to 1.
     */
    void line(double x0, double y0, double x1, double y1, double thickness, int color, double share)
    {
        final double radius = thickness / 2;
        final double dx = x1 - x0;
        final double dy = y1 - y0;
        final double square = Math.max(Double.MIN_NORMAL, dx * dx + dy * dy);
        final int right = getEnd(Math.max(x0, x1) + radius, width);
        final int bottom = getEnd(Math.max(y0, y1) + radius, height);
        for (int y = getStart(Math.min(y0, y1) - radius); y <= bottom; y++)
        {
            for (int x = getStart(Math.min(x0, x1) - radius); x <= right; x++)
            {
                final double fromX = x + HALF - x0;
                final double fromY = y + HALF - y0;
                final double along = Maths.clamp((fromX * dx + fromY * dy) / square, 0, 1);
                final double distance = Maths.length(fromX - along * dx, fromY - along * dy);
                blend(x, y, color, Maths.clamp(radius + HALF - distance, 0, 1) * share);
            }
        }
    }

    /**
     * Add a part to the way being drawn. Its parts never darken each other where they meet.
     * 
     * @param x0 The column of the start.
     * @param y0 The line of the start.
     * @param x1 The column of the end.
     * @param y1 The line of the end.
     * @param thickness The width of the way, in pixels.
     */
    void addPart(double x0, double y0, double x1, double y1, double thickness)
    {
        if (covers == null)
        {
            covers = new float[pixels.length];
        }
        if (last < 0)
        {
            first = height;
        }
        final double radius = thickness / 2;
        final double dx = x1 - x0;
        final double dy = y1 - y0;
        final double square = Math.max(Double.MIN_NORMAL, dx * dx + dy * dy);
        final int right = getEnd(Math.max(x0, x1) + radius, width);
        final int bottom = getEnd(Math.max(y0, y1) + radius, height);
        final int top = getStart(Math.min(y0, y1) - radius);
        for (int y = top; y <= bottom; y++)
        {
            for (int x = getStart(Math.min(x0, x1) - radius); x <= right; x++)
            {
                final double fromX = x + HALF - x0;
                final double fromY = y + HALF - y0;
                final double along = Maths.clamp((fromX * dx + fromY * dy) / square, 0, 1);
                final double distance = Maths.length(fromX - along * dx, fromY - along * dy);
                final int index = y * width + x;
                covers[index] = Math.max(covers[index], (float) Maths.clamp(radius + HALF - distance, 0, 1));
            }
        }
        first = Math.min(first, top);
        last = Math.max(last, bottom);
    }

    /**
     * Paint the way that was drawn, and start another one.
     * 
     * @param color The color.
     * @param share How much it covers what is under it, from 0 to 1.
     */
    void paintWay(int color, double share)
    {
        for (int i = first * width; i < (last + 1) * width; i++)
        {
            if (covers[i] > 0)
            {
                blend(i % width, i / width, color, covers[i] * share);
                covers[i] = 0;
            }
        }
        last = -1;
    }

    /**
     * Fill a shape without a hollow.
     * 
     * @param color The color.
     * @param share How much it covers what is under it, from 0 to 1.
     * @param points The column and the line of each corner.
     */
    void fill(int color, double share, double... points)
    {
        double left = points[0];
        double top = points[1];
        double right = left;
        double bottom = top;
        for (int i = 2; i < points.length; i += 2)
        {
            left = Math.min(left, points[i]);
            right = Math.max(right, points[i]);
            top = Math.min(top, points[i + 1]);
            bottom = Math.max(bottom, points[i + 1]);
        }
        final double[] sides = getSides(points);
        final int endX = getEnd(right - 1, width);
        final int endY = getEnd(bottom - 1, height);
        for (int y = getStart(top + 1); y <= endY; y++)
        {
            for (int x = getStart(left + 1); x <= endX; x++)
            {
                blend(x, y, color, getCover(sides, x + HALF, y + HALF) * share);
            }
        }
    }

    /**
     * Fill a rectangle.
     * 
     * @param x0 The column of a side.
     * @param y0 The line of a side.
     * @param x1 The column of the opposite side.
     * @param y1 The line of the opposite side.
     * @param color The color.
     * @param share How much it covers what is under it, from 0 to 1.
     */
    void fillBox(double x0, double y0, double x1, double y1, int color, double share)
    {
        fill(color, share, x0, y0, x1, y0, x1, y1, x0, y1);
    }

    /**
     * Get the first pixel of a shape.
     * 
     * @param edge The edge of the shape.
     * @return The column or line.
     */
    private static int getStart(double edge)
    {
        return Math.max(0, (int) Math.floor(edge - 1));
    }

    /**
     * Get the last pixel of a shape.
     * 
     * @param edge The edge of the shape.
     * @param size The size of the canvas.
     * @return The column or line.
     */
    private static int getEnd(double edge, int size)
    {
        return Math.min(size - 1, (int) Math.ceil(edge + 1));
    }

    /**
     * Get the sides of a shape as planes, the inside at a positive distance.
     * 
     * @param points The column and the line of each corner.
     * @return The factor of the column, the factor of the line and the constant of each side.
     */
    private static double[] getSides(double... points)
    {
        final double[] sides = new double[points.length / 2 * 3]; // CHECKSTYLE IGNORE LINE: MagicNumber|TrailingComment
        double area = 0;
        for (int i = 0; i < points.length; i += 2)
        {
            final int next = (i + 2) % points.length;
            area += points[i] * points[next + 1] - points[next] * points[i + 1];
        }
        final double sign = area >= 0 ? 1 : -1;
        int side = 0;
        for (int i = 0; i < points.length; i += 2)
        {
            final int next = (i + 2) % points.length;
            final double x = points[next] - points[i];
            final double y = points[next + 1] - points[i + 1];
            final double factor = sign / Math.max(Double.MIN_NORMAL, Maths.length(x, y));
            sides[side] = -y * factor;
            sides[side + 1] = x * factor;
            sides[side + 2] = (y * points[i] - x * points[i + 1]) * factor;
            side += 3; // CHECKSTYLE IGNORE LINE: MagicNumber|TrailingComment
        }
        return sides;
    }

    /**
     * Get how much of a pixel is in a shape.
     * 
     * @param sides The sides of the shape.
     * @param x The column of the middle of the pixel.
     * @param y The line of the middle of the pixel.
     * @return The share, from 0 to 1.
     */
    private static double getCover(double[] sides, double x, double y)
    {
        double cover = 1;
        for (int i = 0; i < sides.length; i += 3) // CHECKSTYLE IGNORE LINE: MagicNumber|TrailingComment
        {
            cover = Math.min(cover, sides[i] * x + sides[i + 1] * y + sides[i + 2] + HALF);
        }
        return cover;
    }
}
