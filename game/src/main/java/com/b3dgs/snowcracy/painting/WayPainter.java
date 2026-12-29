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
        final Terrain terrain = subject.terrain();
        final double size = panorama.getSize();
        double x = 0;
        double y = 0;
        boolean drawn = false;
        for (int i = 0; i < RIVER_POINTS; i++)
        {
            final double u = i * 0.0015;
            final double v = terrain.getValley(u) + 0.005 * Maths.sin(u * 43 + 1) + 0.0025 * Maths.sin(u * 101);
            final double nextX = panorama.getX(u, v);
            final double nextY = panorama.getY(u, v);
            final boolean visible = panorama.isVisible(u, v) && !terrain.isLake(u, v);
            if (visible && drawn)
            {
                canvas.line(x, y + 1.2 * size, nextX, nextY + 1.2 * size, 3.2 * size, Ink.DEEP, 0.35);
                canvas.line(x, y, nextX, nextY, 2.6 * size, Ink.WATER, 0.9);
            }
            x = nextX;
            y = nextY;
            drawn = visible;
        }
    }

    /**
     * Paint the roads, under the forest.
     */
    void paintRoads()
    {
        final Town town = subject.resort().town();
        town.roads().forEach(road -> paint(road, new Pen(4.4, 0.8, Ink.ROAD_EDGE, 0.55), true));
        town.roads().forEach(road -> paint(road, new Pen(3, 0, Ink.ROAD, 0.95), true));
    }

    /**
     * Paint the streets.
     */
    void paintStreets()
    {
        final Town town = subject.resort().town();
        town.streets().forEach(street -> paint(street, new Pen(4.4, 0.6, Ink.STREET_EDGE, 0.4), false));
        town.streets().forEach(street -> paint(street, new Pen(3.2, 0, Ink.ROAD, 0.9), false));
    }

    /**
     * Paint a way.
     * 
     * @param path The points of the way.
     * @param pen What it is painted with.
     * @param far <code>true</code> if it goes far: hidden parts are left out, and it is less wide in the distance.
     */
    private void paint(Path path, Pen pen, boolean far)
    {
        final double size = panorama.getSize();
        for (int i = 1; i < path.size(); i++)
        {
            final double u0 = path.getX(i - 1) / Terrain.SIZE;
            final double v0 = path.getY(i - 1) / Terrain.SIZE;
            final double u1 = path.getX(i) / Terrain.SIZE;
            final double v1 = path.getY(i) / Terrain.SIZE;
            if (!far || panorama.isVisible(u0, v0) && panorama.isVisible(u1, v1))
            {
                final double scale = far ? panorama.getScale(v0) / panorama.getScale(ROAD_DEPTH) : 1;
                canvas.line(panorama.getX(u0, v0),
                            panorama.getY(u0, v0) + pen.drop * size,
                            panorama.getX(u1, v1),
                            panorama.getY(u1, v1) + pen.drop * size,
                            pen.width * size * scale,
                            pen.color,
                            pen.share);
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
