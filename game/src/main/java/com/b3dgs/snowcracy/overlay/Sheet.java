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

import java.util.List;

import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * What every part of the map is drawn with.
 * 
 * @param pen Keeps the shapes.
 * @param fonts The fonts.
 * @param words The texts.
 * @param room The places taken.
 * @param unit The pixels of the picture for a pixel of the drawing of the symbols and of the size of the texts.
 * @param closeness How much closer than the whole map it is seen, 1 for the whole map.
 * @param panorama The view.
 * @param resort The resort.
 */
record Sheet(Sketch pen,
             Fonts fonts,
             Words words,
             Room room,
             double unit,
             double closeness,
             Panorama panorama,
             Resort resort)
{
    /** The color of the lines and of the names. */
    static final int BLACK = 0xFF14161E;
    /** The color of the titles. */
    static final int NAVY = 0xFF122C5C;
    /** The color of what is over a dark ground. */
    static final int WHITE = 0xFFFFFFFF;
    /** The color around the names. */
    static final int HALO = 0xEBFFFFFF;
    /** The points of a bend between two points of a run, where it is seen closer. */
    private static final int BENDS = 4;
    /** The width of the line around the letters, in units. */
    private static final double EDGE = 2.8;

    /**
     * Get how many times something is drawn along a line, so that a part of the map seen closer has it too.
     * 
     * @param length The length of the line, in pixels.
     * @param space The length for each time, in units.
     * @return The count, 1 on the whole map.
     */
    int getRepeats(double length, double space)
    {
        return closeness > 1 ? Math.max(1, (int) (length / (space * unit))) : 1;
    }

    /**
     * Get the column of a place.
     * 
     * @param x The place from left to right, in meters.
     * @param y The place from front to back, in meters.
     * @return The column, in pixels.
     */
    double getX(double x, double y)
    {
        return panorama.getX(x / Terrain.SIZE, y / Terrain.SIZE);
    }

    /**
     * Get the line of a place.
     * 
     * @param x The place from left to right, in meters.
     * @param y The place from front to back, in meters.
     * @return The line, in pixels.
     */
    double getY(double x, double y)
    {
        return panorama.getY(x / Terrain.SIZE, y / Terrain.SIZE);
    }

    /**
     * Get the line of a run or of a trail on the map, rounder where it is seen closer.
     * 
     * @param path The line.
     * @return The line, in pixels.
     */
    Route getRoute(Path path)
    {
        final Path line = panorama.getZoom() > 1 ? path.bend(BENDS) : path;
        final double[] xs = new double[line.size()];
        final double[] ys = new double[xs.length];
        final boolean[] visible = new boolean[xs.length];
        for (int i = 0; i < xs.length; i++)
        {
            xs[i] = getX(line.getX(i), line.getY(i));
            ys[i] = getY(line.getX(i), line.getY(i));
            visible[i] = panorama.isVisible(line.getX(i) / Terrain.SIZE, line.getY(i) / Terrain.SIZE);
        }
        return new Route(xs, ys, visible);
    }

    /**
     * Get the line of a lift.
     * 
     * @param lift The lift.
     * @return The line, from its bottom to its top.
     */
    Route getRoute(Lift lift)
    {
        return getRoute(resort.getLine(lift));
    }

    /**
     * Get the line of a cable.
     * 
     * @param line The places where it turns or ends.
     * @return The line, always visible.
     */
    Route getRoute(List<GroundPoint> line)
    {
        final double[] xs = new double[line.size()];
        final double[] ys = new double[xs.length];
        final boolean[] visible = new boolean[xs.length];
        for (int i = 0; i < xs.length; i++)
        {
            xs[i] = getX(line.get(i).x(), line.get(i).y());
            ys[i] = getY(line.get(i).x(), line.get(i).y());
            visible[i] = true;
        }
        return new Route(xs, ys, visible);
    }

    /**
     * Tell whether a lift passes on a place.
     * 
     * @param box The place.
     * @return <code>true</code> if one does.
     */
    boolean isUnderLift(Box box)
    {
        for (final Lift lift : resort.lifts())
        {
            final Route route = getRoute(lift);
            for (int i = 1; i < route.size(); i++)
            {
                if (box.isCrossed(route.getX(i - 1), route.getY(i - 1), route.getX(i), route.getY(i)))
                {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Write a text.
     * 
     * @param text The text.
     * @param font The font.
     * @param size The size of the letters, in units.
     * @param color The color.
     * @param x The column of its start, in pixels.
     * @param y The line under the letters, in pixels.
     */
    void write(String text, OutlineFont font, double size, int color, double x, double y)
    {
        double column = x;
        for (int i = 0; i < text.length(); i++)
        {
            pen.fill(font.getOutline(text.charAt(i)), Placement.at(column, y, size * unit), color);
            column += font.getWidth(text.substring(i, i + 1), size * unit);
        }
    }

    /**
     * Write a name with a light line around its letters.
     * 
     * @param text The name.
     * @param size The size of the letters, in units.
     * @param x The column of its middle, in pixels.
     * @param y The line under the letters, in pixels.
     */
    void writeName(String text, double size, double x, double y)
    {
        final OutlineFont font = fonts.italic();
        final double start = x - font.getWidth(text, size * unit) / 2;
        writeEdge(text, font, size, HALO, start, y);
        write(text, font, size, BLACK, start, y);
    }

    /**
     * Draw a line around the letters of a text.
     * 
     * @param text The text.
     * @param font The font.
     * @param size The size of the letters, in units.
     * @param color The color.
     * @param x The column of its start, in pixels.
     * @param y The line under the letters, in pixels.
     */
    void writeEdge(String text, OutlineFont font, double size, int color, double x, double y)
    {
        double column = x;
        for (int i = 0; i < text.length(); i++)
        {
            pen.draw(font.getOutline(text.charAt(i)), Placement.at(column, y, size * unit), EDGE * unit, color);
            column += font.getWidth(text.substring(i, i + 1), size * unit);
        }
    }
}
