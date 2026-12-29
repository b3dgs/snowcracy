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

import com.b3dgs.snowcracy.overlay.MapOverlay;
import com.b3dgs.snowcracy.painting.Painting;
import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.terrain.SnowLines;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * An area seen at one size of picture: the painted mountain, over which the lifts and runs are drawn again after each
 * change, and the link between the pixels and the ground.
 */
public final class MapView
{
    /** The smallest size of the marks over the map, for the size they are drawn for. */
    private static final double MIN_UNIT = 0.8;

    /** The view. */
    private final Panorama panorama;
    /** The side of the mountain. */
    private final Exposure exposure;
    /** The painted mountain, without lift, run or text. */
    private final Painting painting;

    /**
     * Create the view.
     * 
     * @param panorama The view.
     * @param exposure The side of the mountain.
     * @param painting The painted mountain, of the size of the view.
     */
    public MapView(Panorama panorama, Exposure exposure, Painting painting)
    {
        super();
        this.panorama = panorama;
        this.exposure = exposure;
        this.painting = painting;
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
        return Math.max(MIN_UNIT, panorama.getSize());
    }

    /**
     * Draw the map of a resort. Several threads can do it at the same time.
     * 
     * @param resort The resort.
     * @param snow Where the ground is white.
     * @param overlay Draws the runs, the lifts and the names.
     * @return The pixels, row by row, opaque.
     */
    public int[] draw(Resort resort, SnowLines snow, MapOverlay overlay)
    {
        final int[] pixels = painting.draw(snow);
        overlay.draw(panorama, resort, exposure, pixels);
        return pixels;
    }

    /**
     * Get the column of a point.
     * 
     * @param point The point.
     * @return The column, in pixels.
     */
    public double getX(GroundPoint point)
    {
        return panorama.getX(point.x() / Terrain.SIZE, point.y() / Terrain.SIZE);
    }

    /**
     * Get the line of a point.
     * 
     * @param point The point.
     * @return The line, in pixels from the top.
     */
    public double getY(GroundPoint point)
    {
        return panorama.getY(point.x() / Terrain.SIZE, point.y() / Terrain.SIZE);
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
        final double v = panorama.getDepth((int) y * width + (int) x);
        final double u = panorama.getU(x, v);
        return isShare(u) && isShare(v) ? new GroundPoint(u * Terrain.SIZE, v * Terrain.SIZE) : null;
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
