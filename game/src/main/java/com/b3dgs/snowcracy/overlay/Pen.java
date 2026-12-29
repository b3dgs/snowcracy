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
package com.b3dgs.snowcracy.overlay;

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * Draws shapes on the pixels of a picture, with smooth edges. The parts of a shape never darken each other where they
 * meet.
 */
final class Pen
{
    /** The middle of a pixel. */
    private static final double HALF = 0.5;
    /** The bits of a channel. */
    private static final int BITS = 8;
    /** The highest value of a channel. */
    private static final int MAX = 255;
    /** The place of the red channel. */
    private static final int RED = 2 * BITS;
    /** The place of the alpha channel. */
    private static final int ALPHA = 3 * BITS;

    /** The width of the picture, in pixels. */
    private final int width;
    /** The height of the picture, in pixels. */
    private final int height;
    /** The column of the drawing at the left of the picture. */
    private final double originX;
    /** The line of the drawing at the top of the picture. */
    private final double originY;
    /** The pixels, row by row. */
    private final int[] pixels;
    /** How much of each pixel the current shape covers, or how this changes from the pixel before. */
    private final float[] covers;
    /** The first column of the current shape. */
    private int left;
    /** The first line of the current shape. */
    private int top;
    /** The last column of the current shape. */
    private int right;
    /** The last line of the current shape. */
    private int bottom;

    /**
     * Create a pen.
     * 
     * @param width The width of the picture, in pixels.
     * @param height The height of the picture, in pixels.
     * @param pixels The pixels to draw on, row by row, opaque.
     */
    Pen(int width, int height, int[] pixels)
    {
        this(width, height, pixels, 0, 0);
    }

    /**
     * Create a pen for a part of a drawing.
     * 
     * @param width The width of the picture, in pixels.
     * @param height The height of the picture, in pixels.
     * @param pixels The pixels to draw on, row by row, opaque or transparent.
     * @param originX The column of the drawing at the left of the picture.
     * @param originY The line of the drawing at the top of the picture.
     */
    Pen(int width, int height, int[] pixels, double originX, double originY)
    {
        super();
        this.width = width;
        this.height = height;
        this.pixels = pixels;
        this.originX = originX;
        this.originY = originY;
        covers = new float[width * height];
    }

    /**
     * Get the width of the picture.
     * 
     * @return The width, in pixels.
     */
    int getWidth()
    {
        return width;
    }

    /**
     * Get the height of the picture.
     * 
     * @return The height, in pixels.
     */
    int getHeight()
    {
        return height;
    }

    /**
     * Fill a closed shape.
     * 
     * @param outline The shape.
     * @param placement Where it is drawn.
     * @param color The color, with its alpha.
     */
    void fill(Outline outline, Placement placement, int color)
    {
        measure(outline, placement, 1);
        for (int line = 0; line < outline.getLines(); line++)
        {
            final int start = outline.getStart(line);
            int last = outline.getEnd(line) - 1;
            for (int i = start; i < outline.getEnd(line); i++)
            {
                addEdge(placement.getX(outline, last) - originX,
                        placement.getY(outline, last) - originY,
                        placement.getX(outline, i) - originX,
                        placement.getY(outline, i) - originY);
                last = i;
            }
        }
        for (int y = top; y <= bottom; y++)
        {
            float sum = 0;
            for (int x = left; x <= right; x++)
            {
                sum += covers[y * width + x];
                covers[y * width + x] = Math.abs(sum);
            }
        }
        paint(color);
    }

    /**
     * Draw the lines of a shape, with round ends and corners.
     * 
     * @param outline The shape.
     * @param placement Where it is drawn.
     * @param thickness The width of the lines, in pixels.
     * @param color The color, with its alpha.
     */
    void draw(Outline outline, Placement placement, double thickness, int color)
    {
        final double radius = thickness / 2;
        measure(outline, placement, radius + 1);
        for (int line = 0; line < outline.getLines(); line++)
        {
            final int start = outline.getStart(line);
            final int end = outline.getEnd(line);
            for (int i = start + 1; i < end; i++)
            {
                addLine(outline, placement, i - 1, i, radius);
            }
            if (outline.isClosed())
            {
                addLine(outline, placement, end - 1, start, radius);
            }
        }
        paint(color);
    }

    /**
     * Find the pixels of a shape.
     * 
     * @param outline The shape.
     * @param placement Where it is drawn.
     * @param margin The pixels around it.
     */
    private void measure(Outline outline, Placement placement, double margin)
    {
        double minX = width;
        double minY = height;
        double maxX = 0;
        double maxY = 0;
        for (int i = 0; i < outline.size(); i++)
        {
            final double x = placement.getX(outline, i) - originX;
            final double y = placement.getY(outline, i) - originY;
            minX = Math.min(minX, x);
            maxX = Math.max(maxX, x);
            minY = Math.min(minY, y);
            maxY = Math.max(maxY, y);
        }
        left = Math.max(0, (int) Math.floor(minX - margin));
        top = Math.max(0, (int) Math.floor(minY - margin));
        right = Math.min(width - 1, (int) Math.ceil(maxX + margin));
        bottom = Math.min(height - 1, (int) Math.ceil(maxY + margin));
    }

    /**
     * Add an edge of a closed shape: each line of the picture it crosses is covered on its right.
     * 
     * @param x0 The column of its start.
     * @param y0 The line of its start.
     * @param x1 The column of its end.
     * @param y1 The line of its end.
     */
    private void addEdge(double x0, double y0, double x1, double y1)
    {
        final double from = Maths.clamp(Math.min(y0, y1), 0, height);
        final double to = Maths.clamp(Math.max(y0, y1), 0, height);
        final double sign = y0 < y1 ? 1 : -1;
        for (int y = (int) from; y < to; y++)
        {
            final double start = Math.max(from, y);
            final double end = Math.min(to, y + 1.0);
            final double first = Maths.mix(x0, x1, (start - y0) / (y1 - y0));
            final double last = Maths.mix(x0, x1, (end - y0) / (y1 - y0));
            addSlice(y, Math.min(first, last), Math.max(first, last), sign * (end - start));
        }
    }

    /**
     * Add the part of an edge in a line of the picture.
     * 
     * @param y The line of the picture.
     * @param from The column where the edge comes in.
     * @param to The column where the edge goes out, not before the other one.
     * @param cover What the pixels after it gain.
     */
    private void addSlice(int y, double from, double to, double cover)
    {
        final double start = Maths.clamp(from, 0, width);
        final double end = Maths.clamp(to, 0, width);
        final double size = end - start;
        double before = 0;
        for (int x = (int) start; x <= (int) end; x++)
        {
            final double done;
            if (size > 0)
            {
                // The share of the pixel on the right of the edge, for the part of the edge already passed.
                final double inside = Math.max(start, x);
                final double outside = Math.min(end, x + 1.0);
                final double passed = (outside - inside) / size;
                done = (inside - start) / size + passed * (x + 1 - (inside + outside) / 2);
            }
            else
            {
                done = x + 1 - start;
            }
            add(y, x, cover * (done - before));
            before = done;
        }
        add(y, (int) end + 1, cover * (1 - before));
    }

    /**
     * Change the cover from a pixel to the end of its line.
     * 
     * @param y The line.
     * @param x The column.
     * @param cover What is added.
     */
    private void add(int y, int x, double cover)
    {
        if (x < width)
        {
            covers[y * width + x] += (float) cover;
        }
    }

    /**
     * Add a line with round ends.
     * 
     * @param outline The shape.
     * @param placement Where it is drawn.
     * @param from The index of its first point.
     * @param to The index of its last point.
     * @param radius Half of its width, in pixels.
     */
    private void addLine(Outline outline, Placement placement, int from, int to, double radius)
    {
        final double x0 = placement.getX(outline, from) - originX;
        final double y0 = placement.getY(outline, from) - originY;
        final double dx = placement.getX(outline, to) - originX - x0;
        final double dy = placement.getY(outline, to) - originY - y0;
        final double square = Math.max(Double.MIN_NORMAL, dx * dx + dy * dy);
        final int endX = Math.min(right, (int) Math.ceil(Math.max(x0, x0 + dx) + radius));
        final int endY = Math.min(bottom, (int) Math.ceil(Math.max(y0, y0 + dy) + radius));
        for (int y = Math.max(top, (int) Math.floor(Math.min(y0, y0 + dy) - radius - 1)); y <= endY; y++)
        {
            for (int x = Math.max(left, (int) Math.floor(Math.min(x0, x0 + dx) - radius - 1)); x <= endX; x++)
            {
                final double fromX = x + HALF - x0;
                final double fromY = y + HALF - y0;
                final double along = Maths.clamp((fromX * dx + fromY * dy) / square, 0, 1);
                final double distance = Maths.length(fromX - along * dx, fromY - along * dy);
                final int index = y * width + x;
                covers[index] = Math.max(covers[index], (float) (radius + HALF - distance));
            }
        }
    }

    /**
     * Paint the current shape, then forget it.
     * 
     * @param color The color, with its alpha.
     */
    private void paint(int color)
    {
        final double alpha = (color >>> ALPHA) / (double) MAX;
        for (int y = top; y <= bottom; y++)
        {
            for (int i = y * width + left; i <= y * width + right; i++)
            {
                if (covers[i] > 0)
                {
                    pixels[i] = blend(pixels[i], color, Math.min(1, covers[i]) * alpha);
                }
                covers[i] = 0;
            }
        }
    }

    /**
     * Get a color over another one.
     * 
     * @param under The color under.
     * @param over The color over.
     * @param share The share of the color over, from 0 to 1.
     * @return The color, as opaque as both together.
     */
    private static int blend(int under, int over, double share)
    {
        final double kept = (under >>> ALPHA) / (double) MAX * (1 - share);
        final double alpha = share + kept;
        final double part = share / alpha;
        return (int) Math.round(alpha * MAX) << ALPHA
               | blend(under, over, part, RED)
               | blend(under, over, part, BITS)
               | blend(under, over, part, 0);
    }

    /**
     * Get a channel of a color over another one.
     * 
     * @param under The color under.
     * @param over The color over.
     * @param share The share of the color over, from 0 to 1.
     * @param shift The place of the channel.
     * @return The channel, at its place.
     */
    private static int blend(int under, int over, double share, int shift)
    {
        final int from = under >> shift & MAX;
        final int to = over >> shift & MAX;
        return (int) Math.round(from + (to - from) * share) << shift;
    }
}
