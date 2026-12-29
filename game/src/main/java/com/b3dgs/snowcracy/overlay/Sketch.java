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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.snowcracy.numeric.Pause;

/**
 * What is drawn over the picture of the map, kept as shapes: any part of it is painted later, on its own, and the parts
 * fit together to the pixel. Once drawn, several threads can paint it at the same time.
 */
public final class Sketch
{
    /** The width of the whole drawing, in pixels. */
    private final int width;
    /** The height of the whole drawing, in pixels. */
    private final int height;
    /** The shapes, in the order they are drawn. */
    private final List<Shape> shapes = new ArrayList<>();

    /**
     * Create an empty drawing.
     * 
     * @param width The width of the whole drawing, in pixels.
     * @param height The height of the whole drawing, in pixels.
     */
    Sketch(int width, int height)
    {
        super();
        this.width = width;
        this.height = height;
    }

    /**
     * Get the width of the whole drawing.
     * 
     * @return The width, in pixels.
     */
    public int getWidth()
    {
        return width;
    }

    /**
     * Get the height of the whole drawing.
     * 
     * @return The height, in pixels.
     */
    public int getHeight()
    {
        return height;
    }

    /**
     * Paint a part.
     * 
     * @param left The first column of the part.
     * @param top The first line of the part.
     * @param partWidth The width of the part, in pixels.
     * @param partHeight The height of the part, in pixels.
     * @param pause The pauses of the painting.
     * @return The pixels, row by row, transparent where nothing is drawn, <code>null</code> if nothing is.
     */
    public int[] paint(int left, int top, int partWidth, int partHeight, Pause pause)
    {
        final Box part = new Box(left, top, partWidth, partHeight);
        int[] pixels = null;
        Pen pen = null;
        for (final Shape shape : shapes)
        {
            if (shape.box.intersects(part))
            {
                if (pen == null)
                {
                    pixels = new int[partWidth * partHeight];
                    pen = new Pen(partWidth, partHeight, pixels, left, top);
                }
                pause.take();
                if (shape.thickness > 0)
                {
                    pen.draw(shape.outline, shape.placement, shape.thickness, shape.color);
                }
                else
                {
                    pen.fill(shape.outline, shape.placement, shape.color);
                }
            }
        }
        return pixels;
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
        add(outline, placement, 0, color);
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
        add(outline, placement, thickness, color);
    }

    /**
     * Add a shape.
     * 
     * @param outline The shape.
     * @param placement Where it is drawn.
     * @param thickness The width of the lines, in pixels, 0 to fill it.
     * @param color The color, with its alpha.
     */
    private void add(Outline outline, Placement placement, double thickness, int color)
    {
        double left = Double.MAX_VALUE;
        double top = Double.MAX_VALUE;
        double right = -Double.MAX_VALUE;
        double bottom = -Double.MAX_VALUE;
        for (int i = 0; i < outline.size(); i++)
        {
            final double x = placement.getX(outline, i);
            final double y = placement.getY(outline, i);
            left = Math.min(left, x);
            right = Math.max(right, x);
            top = Math.min(top, y);
            bottom = Math.max(bottom, y);
        }
        // An edge is smooth over a pixel.
        final double margin = thickness / 2 + 1;
        final Box box = new Box(left - margin, top - margin, right - left + 2 * margin, bottom - top + 2 * margin);
        shapes.add(new Shape(outline, placement, thickness, color, box));
    }

    /**
     * A shape.
     * 
     * @param outline Its lines.
     * @param placement Where it is drawn.
     * @param thickness The width of its lines, in pixels, 0 to fill it.
     * @param color The color, with its alpha.
     * @param box The place it covers.
     */
    private record Shape(Outline outline, Placement placement, double thickness, int color, Box box)
    {
        // Values only.
    }
}
