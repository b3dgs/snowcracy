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

import java.util.List;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Town;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Paints the river, the roads and the streets.
 */
final class WayPainter
{
    // CHECKSTYLE OFF: MagicNumber (the shape of the river, each read once beside what it does)

    /** The points of the river. */
    private static final int RIVER_POINTS = 667;
    /** The place from front to back where a road has its own width. */
    private static final double ROAD_DEPTH = 0.1;
    /** The parts a line is cut in between two points to be seen from close. */
    private static final int BENDS = 4;

    /** What is painted. */
    private final Subject subject;
    /** The view. */
    private final Panorama panorama;
    /** The picture. */
    private final Canvas canvas;

    /**
     * Create the painter.
     * 
     * @param subject What is painted.
     * @param canvas The picture.
     */
    WayPainter(Subject subject, Canvas canvas)
    {
        super();
        this.subject = subject;
        panorama = subject.panorama();
        this.canvas = canvas;
    }

    /**
     * Paint the river.
     */
    void paintRiver()
    {
        paintRiver(new Pen(3.2, 1.2, Ink.DEEP, 0.35));
        paintRiver(new Pen(2.6, 0, Ink.WATER, 0.9));
    }

    /**
     * Paint the river.
     * 
     * @param pen What it is painted with.
     */
    private void paintRiver(Pen pen)
    {
        final Terrain terrain = subject.terrain();
        final double size = panorama.getSize();
        final double drop = pen.drop * size;
        double x = 0;
        double y = 0;
        boolean drawn = false;
        for (int i = 0; i < RIVER_POINTS; i++)
        {
            final double u = i * 0.0015;
            final double line = terrain.getValley(u);
            final double place = terrain.getFirstU(u, line);
            final double v = line + 0.005 * Maths.sin(place * 43 + 1) + 0.0025 * Maths.sin(place * 101);
            final double nextX = panorama.getX(u, v);
            final double nextY = panorama.getY(u, v);
            final boolean visible = isShown(u, v) && !terrain.isLake(u, v);
            if (visible && drawn)
            {
                canvas.addPart(x, y + drop, nextX, nextY + drop, pen.width * size);
            }
            x = nextX;
            y = nextY;
            drawn = visible;
        }
        canvas.paintWay(pen.color, pen.share);
    }

    /**
     * Tell whether a part of a way is painted: what is seen, and what leaves the picture by a side, up to its edge.
     * 
     * @param u The place from left to right.
     * @param v The place from front to back.
     * @return <code>true</code> to paint it.
     */
    private boolean isShown(double u, double v)
    {
        final Panorama whole = panorama.getWhole();
        final double x = whole.getX(u, v);
        return x < 0 || x >= whole.getWidth() || panorama.isVisible(u, v);
    }

    /**
     * Paint the roads, under the forest.
     */
    void paintRoads()
    {
        final Town town = subject.resort().town();
        paint(town.roads(), new Pen(4.4, 0.8, Ink.ROAD_EDGE, 0.55), true);
        paint(town.roads(), new Pen(3, 0, Ink.ROAD, 0.95), true);
    }

    /**
     * Paint the streets.
     */
    void paintStreets()
    {
        final Town town = subject.resort().town();
        paint(town.streets(), new Pen(4.4, 0.6, Ink.STREET_EDGE, 0.4), false);
        paint(town.streets(), new Pen(3.2, 0, Ink.ROAD, 0.9), false);
    }

    /**
     * Paint ways as one: they do not darken each other where they cross.
     * 
     * @param paths The ways.
     * @param pen What they are painted with.
     * @param far <code>true</code> if they go far: hidden parts are left out, and they are less wide in the distance.
     */
    private void paint(List<Path> paths, Pen pen, boolean far)
    {
        for (final Path path : paths)
        {
            add(far && panorama.getZoom() > 1 ? path.bend(BENDS) : path, pen, far);
        }
        canvas.paintWay(pen.color, pen.share);
    }

    /**
     * Draw a way.
     * 
     * @param path The points of the way.
     * @param pen What it is painted with.
     * @param far <code>true</code> if it goes far: hidden parts are left out, and it is less wide in the distance.
     */
    private void add(Path path, Pen pen, boolean far)
    {
        final double size = panorama.getSize();
        for (int i = 1; i < path.size(); i++)
        {
            final double u0 = path.getX(i - 1) / Terrain.SIZE;
            final double v0 = path.getY(i - 1) / Terrain.SIZE;
            final double u1 = path.getX(i) / Terrain.SIZE;
            final double v1 = path.getY(i) / Terrain.SIZE;
            if (!far || isShown(u0, v0) && isShown(u1, v1))
            {
                final double scale = far ? panorama.getScale(v0) / panorama.getScale(ROAD_DEPTH) : 1;
                canvas.addPart(panorama.getX(u0, v0),
                               panorama.getY(u0, v0) + pen.drop * size,
                               panorama.getX(u1, v1),
                               panorama.getY(u1, v1) + pen.drop * size,
                               pen.width * size * scale);
            }
        }
    }

    /**
     * What a way is painted with.
     * 
     * @param width The width, in pixels of a picture of the reference size.
     * @param drop How much lower it is painted, in pixels of a picture of the reference size.
     * @param color The color.
     * @param share How much it covers what is under it, from 0 to 1.
     */
    private record Pen(double width, double drop, int color, double share)
    {
        // Values only.
    }
}
