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

import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.overlay.MapOverlay;
import com.b3dgs.snowcracy.overlay.Plate;
import com.b3dgs.snowcracy.overlay.Sketch;
import com.b3dgs.snowcracy.painting.Look;
import com.b3dgs.snowcracy.painting.Painting;
import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Station;
import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * An area seen at one size of picture: the painted mountain, whole or a part of it closer, what is drawn over it after
 * each change of the resort, and the link between the pixels and the ground.
 */
public final class MapView
{
    /** The size at which places are computed, so that they are the same however close they are looked at. */
    private static final double CLOSE = 2;
    /** How far from the depth of a pixel the depth of a point in it is searched, in sides of the area. */
    private static final double REACH = 0.004;
    /** The steps of this search: each one halves the error. */
    private static final int STEPS = 16;

    /** The view. */
    private final Panorama panorama;
    /** The ground. */
    private final Terrain terrain;
    /** The same view, closer: it gives the places between the pixels. */
    private final Panorama exact;
    /** The side of the mountain. */
    private final Exposure exposure;
    /** The painted mountain, without lift, run or text. */
    private final Painting painting;
    /** Paints the parts closer. */
    private final GroundSource parts;

    /**
     * Create the view.
     * 
     * @param panorama The view.
     * @param exposure The side of the mountain.
     * @param painting The painted mountain, of the size of the view.
     * @param parts Paints the parts of this mountain closer.
     */
    public MapView(Panorama panorama, Exposure exposure, Painting painting, GroundSource parts)
    {
        super();
        this.panorama = panorama;
        terrain = panorama.getTerrain();
        this.exposure = exposure;
        this.painting = painting;
        this.parts = parts;
        exact = panorama.cut(CLOSE, 0, 0, 0, 0);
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
     * Get the width of the picture.
     * 
     * @return The width, in pixels.
     */
    public int getWidth()
    {
        return panorama.getWidth();
    }

    /**
     * Get the height of the picture.
     * 
     * @return The height, in pixels.
     */
    public int getHeight()
    {
        return panorama.getHeight();
    }

    /**
     * Get the size of the marks over the map.
     * 
     * @return The pixels for one of the picture they are drawn for.
     */
    public double getUnit()
    {
        return MapOverlay.getUnit(panorama, 1);
    }

    /**
     * Draw the mountain. Several threads can do it at the same time.
     * 
     * @param look The snow and the town of the day.
     * @return The pixels, row by row, opaque.
     */
    public int[] drawGround(Look look)
    {
        return painting.draw(look);
    }

    /**
     * Paint a square part of the mountain closer. Several threads can do it at the same time.
     * 
     * @param zoom The size against the whole picture.
     * @param left The first column, in pixels of this size.
     * @param top The first line, in pixels of this size.
     * @param side The width and the height, in pixels.
     * @return The part.
     */
    public Painting paintGround(double zoom, int left, int top, int side)
    {
        return parts.paint(zoom, left, top, side);
    }

    /**
     * Draw the runs, the lifts and the names. Several threads can do it at the same time.
     * 
     * @param resort The resort.
     * @param overlay Draws them.
     * @param zoom The size against the whole picture.
     * @param closeness How much closer than the whole map it is seen, 1 for the whole map.
     * @return What goes over the mountain of this size.
     */
    public Sketch drawResort(Resort resort, MapOverlay overlay, double zoom, double closeness)
    {
        return overlay.draw(getSight(zoom), closeness, resort);
    }

    /**
     * Write the title.
     * 
     * @param resort The resort.
     * @param overlay Writes it.
     * @param zoom The size against the whole picture.
     * @return The title.
     */
    public Plate drawTitle(Resort resort, MapOverlay overlay, double zoom)
    {
        return overlay.drawTitle(getSight(zoom), resort, getPause());
    }

    /**
     * Draw the legend.
     * 
     * @param resort The resort.
     * @param overlay Draws it.
     * @param zoom The size against the whole picture.
     * @return The legend.
     */
    public Plate drawLegend(Resort resort, MapOverlay overlay, double zoom)
    {
        return overlay.drawLegend(getSight(zoom), resort, exposure, getPause());
    }

    /**
     * Get the pauses of what is drawn over the mountain on a loading worker.
     * 
     * @return The pauses.
     */
    public Pause getPause()
    {
        return panorama.getPause();
    }

    /**
     * Measure how high and how far the ground seen is, on a loading worker.
     * 
     * @return The ground.
     */
    public Elevations createElevations()
    {
        return new Elevations(panorama, terrain);
    }

    /**
     * Get the column of a point.
     * 
     * @param point The point.
     * @return The column, in pixels.
     */
    public double getX(GroundPoint point)
    {
        return exact.getX(point.x() / Terrain.SIZE, point.y() / Terrain.SIZE) / CLOSE;
    }

    /**
     * Get the line of a point.
     * 
     * @param point The point.
     * @return The line, in pixels from the top.
     */
    public double getY(GroundPoint point)
    {
        return exact.getY(point.x() / Terrain.SIZE, point.y() / Terrain.SIZE) / CLOSE;
    }

    /**
     * Get the line of a station, which can be beyond the edge of this map.
     * 
     * @param station The station.
     * @return The line, in pixels.
     */
    public double getY(Station station)
    {
        return exact.getLine(station.y() / Terrain.SIZE, station.altitude()) / CLOSE;
    }

    /**
     * Tell whether nothing hides a point.
     * 
     * @param point The point.
     * @return <code>true</code> if it is seen.
     */
    public boolean isVisible(GroundPoint point)
    {
        return panorama.isVisible(point.x() / Terrain.SIZE, point.y() / Terrain.SIZE);
    }

    /**
     * Get the point of the ground seen at a pixel.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return The point, <code>null</code> outside the picture, in the sky or behind the area.
     */
    public GroundPoint getGround(double x, double y)
    {
        final int width = panorama.getWidth();
        if (x < 0 || y < 0 || x >= width || y >= panorama.getHeight())
        {
            return null;
        }
        final double v = getDepth(x, y, panorama.getDepth((int) y * width + (int) x));
        final double u = panorama.getU(x, v);
        return isShare(u) && isShare(v) ? new GroundPoint(u * Terrain.SIZE, v * Terrain.SIZE) : null;
    }

    /**
     * Get the view of the whole picture at another size, without its pixels.
     * 
     * @param zoom The size against the whole picture.
     * @return The view.
     */
    private Panorama getSight(double zoom)
    {
        return panorama.cut(zoom, 0, 0, 0, 0);
    }

    /**
     * Get the depth of a point between the pixels.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @param depth The depth of its pixel.
     * @return The depth, the one of the pixel if the ground turns away there.
     */
    private double getDepth(double x, double y, double depth)
    {
        double near = depth - REACH;
        double far = depth + REACH;
        if (getOffset(x, y, near) < 0 || getOffset(x, y, far) > 0)
        {
            return depth;
        }
        for (int i = 0; i < STEPS; i++)
        {
            final double middle = (near + far) / 2;
            if (getOffset(x, y, middle) < 0)
            {
                far = middle;
            }
            else
            {
                near = middle;
            }
        }
        return (near + far) / 2;
    }

    /**
     * Get how far under a line the ground is, at a depth.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @param v The depth.
     * @return The distance, in pixels of the closer view, negative if the ground is over the line.
     */
    private double getOffset(double x, double y, double v)
    {
        return exact.getY(exact.getU(x * CLOSE, v), v) - y * CLOSE;
    }

    /**
     * Tell whether a value is a share of the area.
     * 
     * @param value The value.
     * @return <code>true</code> if it is from 0 to 1.
     */
    private static boolean isShare(double value)
    {
        return value >= 0 && value <= 1;
    }
}
