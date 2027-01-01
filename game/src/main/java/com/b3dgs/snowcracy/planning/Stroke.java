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
package com.b3dgs.snowcracy.planning;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Path;

/**
 * A line over the map, in one piece or in dashes.
 */
final class Stroke
{
    /** The points between two points of a run: it is drawn as on the map seen closer. */
    static final int BENDS = 4;
    /** The length of a yellow dash of a ski route, as on the map. */
    private static final double DASH = 8;
    /** The length of the black between two of them. */
    private static final double GAP = 4;
    /** The shortest piece drawn, in pixels: the rounding never stops the line. */
    private static final double LEAST = 0.01;

    /** The color. */
    private final int color;
    /** The width, in pixels. */
    private final double width;
    /** The columns of the points, in pixels. */
    private final double[] xs;
    /** The lines of the points, in pixels. */
    private final double[] ys;
    /** Whether it is made of dashes. */
    private boolean dashed;

    /**
     * Create the line.
     * 
     * @param color The color.
     * @param width The width, in pixels.
     * @param xs The columns of the points, in pixels.
     * @param ys The lines of the points, in pixels.
     */
    Stroke(int color, double width, double[] xs, double[] ys)
    {
        super();
        this.color = color;
        this.width = width;
        this.xs = xs;
        this.ys = ys;
    }

    /**
     * Find a place on the line.
     * 
     * @param share The part of the line before it, from 0 to 1.
     * @return Its column, its line, and the index of the next point.
     */
    double[] cut(double share)
    {
        double length = 0;
        for (int i = 1; i < xs.length; i++)
        {
            length += getLength(i);
        }
        double left = share * length;
        int next = 1;
        while (next < xs.length - 1 && left > getLength(next))
        {
            left -= getLength(next);
            next++;
        }
        if (xs.length == 1)
        {
            return new double[]
            {
                xs[0], ys[0], 1
            };
        }
        final double part = Maths.clamp(left / Math.max(Double.MIN_NORMAL, getLength(next)), 0, 1);
        return new double[]
        {
            Maths.mix(xs[next - 1], xs[next], part), Maths.mix(ys[next - 1], ys[next], part), next
        };
    }

    /**
     * Get the end of the line.
     * 
     * @param share The part of the line before it, from 0 to 1.
     * @return The rest of the line.
     */
    Stroke getEnd(double share)
    {
        final double[] start = cut(share);
        final int next = (int) start[2];
        final double[] endXs = new double[xs.length - next + 1];
        final double[] endYs = new double[endXs.length];
        endXs[0] = start[0];
        endYs[0] = start[1];
        System.arraycopy(xs, next, endXs, 1, endXs.length - 1);
        System.arraycopy(ys, next, endYs, 1, endYs.length - 1);
        return new Stroke(color, width, endXs, endYs);
    }

    /**
     * Get the length of a part of the line.
     * 
     * @param index The index of the point at its end.
     * @return The length, in pixels.
     */
    private double getLength(int index)
    {
        return Maths.length(xs[index] - xs[index - 1], ys[index] - ys[index - 1]);
    }

    /**
     * Create a line along points of the ground.
     * 
     * @param view The view of the area.
     * @param points The points.
     * @param color The color.
     * @param width The width, in units of the marks of the map.
     * @return The line.
     */
    static Stroke of(MapView view, List<GroundPoint> points, int color, double width)
    {
        final double[] xs = new double[points.size()];
        final double[] ys = new double[points.size()];
        for (int i = 0; i < xs.length; i++)
        {
            xs[i] = view.getX(points.get(i));
            ys[i] = view.getY(points.get(i));
        }
        return new Stroke(color, width, xs, ys);
    }

    /**
     * Get the points of a path, as on the map seen closer.
     * 
     * @param path The path.
     * @return The points.
     */
    static List<GroundPoint> getPoints(Path path)
    {
        final List<GroundPoint> line = new ArrayList<>();
        final Path bent = path.bend(BENDS);
        for (int i = 0; i < bent.size(); i++)
        {
            line.add(bent.getPoint(i));
        }
        return line;
    }

    /**
     * Make dashes of it.
     */
    void setDashed()
    {
        dashed = true;
    }

    /**
     * Draw a line, in one piece or in dashes as long as those of the map.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param left The first column of the map on the display.
     * @param top The first line of the map on the display.
     * @param scale The pixels of the display for one of the map.
     * @param unit The pixels of the display for a unit.
     */
    void draw(CommandBuffer commands,
              Shapes shapes,
              double left,
              double top,
              double scale,
              double unit)
    {
        shapes.color(color).width((float) (width * unit));
        final double dash = dashed ? DASH * unit : Double.MAX_VALUE;
        final double period = dash + GAP * unit;
        double phase = 0;
        for (int i = 1; i < xs.length; i++)
        {
            final double x = left + xs[i - 1] * scale;
            final double y = top + ys[i - 1] * scale;
            final double right = (xs[i] - xs[i - 1]) * scale;
            final double down = (ys[i] - ys[i - 1]) * scale;
            final double length = Maths.length(right, down);
            double done = 0;
            while (done < length)
            {
                final double end = Math.min(length, done + Math.max(LEAST, (phase < dash ? dash : period) - phase));
                if (phase < dash)
                {
                    shapes.line(commands,
                                (float) (x + right * done / length),
                                (float) (y + down * done / length),
                                (float) (x + right * end / length),
                                (float) (y + down * end / length));
                }
                phase += end - done;
                phase -= phase >= period ? period : 0;
                done = end;
            }
        }
    }
}
