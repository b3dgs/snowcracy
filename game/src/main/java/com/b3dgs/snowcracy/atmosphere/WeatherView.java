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
package com.b3dgs.snowcracy.atmosphere;

import java.util.Arrays;

import com.b3dgs.snowcracy.map.Elevations;
import com.b3dgs.snowcracy.viewer.MapCamera;

/**
 * The part of the display where the weather is seen. What falls is as large and as fast however close the map is: it is
 * measured in units, of which the display has always the same number from top to bottom. It moves with the map when the
 * player drags it.
 */
final class WeatherView
{
    /** The height of the display, in units. */
    static final double HEIGHT = 10;
    /** The most panels of a map: the left one, the first one, the right one and the one on the other side. */
    private static final int PANELS = 4;

    /** The camera. */
    private final MapCamera camera;
    /** The ground of each panel, from left to right, <code>null</code> without it. */
    private final Elevations[] grounds = new Elevations[PANELS];
    /** Where each panel is, <code>null</code> before it is unfolded. */
    private final MapCamera[] cameras = new MapCamera[PANELS];
    /** The width of the display, in pixels. */
    private double width = 1;
    /** The height of the display, in pixels. */
    private double lines = 1;
    /** How far the player dragged the map to the right, in pixels. */
    private double shiftX;
    /** How far the player dragged the map down, in pixels. */
    private double shiftY;
    /** The size of the map at the last step. */
    private double scale;
    /** The altitude of the place shown instead of the map, not a number on the map. */
    private double inside = Double.NaN;
    /** The left of the map at the last step. */
    private double left;
    /** The top of the map at the last step. */
    private double top;

    /**
     * Create the view.
     * 
     * @param camera The camera.
     */
    WeatherView(MapCamera camera)
    {
        super();
        this.camera = camera;
    }

    /**
     * Take the size of the display.
     * 
     * @param pixelsWide The width, in pixels.
     * @param pixelsHigh The height, in pixels.
     */
    void setFrame(int pixelsWide, int pixelsHigh)
    {
        width = pixelsWide;
        lines = pixelsHigh;
    }

    /**
     * Take the ground of the first panel, and forget the other ones.
     * 
     * @param elevations The ground, <code>null</code> without a map.
     */
    void setGround(Elevations elevations)
    {
        Arrays.fill(grounds, null);
        setGround(elevations, camera, 0);
    }

    /**
     * Take the ground of a panel.
     * 
     * @param elevations The ground.
     * @param place Where the panel is.
     * @param panel The number of the panel, 0 for the first one.
     */
    void setGround(Elevations elevations, MapCamera place, int panel)
    {
        grounds[panel + 1] = elevations;
        cameras[panel + 1] = place;
    }

    /**
     * Look at a place instead of the map.
     * 
     * @param altitude Its altitude, in meters, not a number on the map.
     */
    void setInside(double altitude)
    {
        inside = altitude;
    }

    /**
     * Get the altitude of the highest place that is seen.
     * 
     * @return The altitude, in meters, 0 without a map.
     */
    double getHighest()
    {
        if (!Double.isNaN(inside))
        {
            return inside;
        }
        double highest = 0;
        for (int i = 0; i < PANELS; i++)
        {
            if (grounds[i] != null && cameras[i].isShown(0, 0))
            {
                highest = Math.max(highest, grounds[i].getTop());
            }
        }
        return highest;
    }

    /**
     * Follow the map when it is dragged. When it changes size, what falls stays where it is.
     */
    void update()
    {
        if (Double.compare(scale, camera.getScale()) == 0)
        {
            shiftX += camera.getLeft() - left;
            shiftY += camera.getTop() - top;
        }
        scale = camera.getScale();
        left = camera.getLeft();
        top = camera.getTop();
    }

    /**
     * Get the size of a unit.
     * 
     * @return The size, in pixels.
     */
    double getUnit()
    {
        return lines / HEIGHT;
    }

    /**
     * Get the width of the display.
     * 
     * @return The width, in units.
     */
    double getWidth()
    {
        return width / getUnit();
    }

    /**
     * Get the left of the display.
     * 
     * @return The place, in units.
     */
    double getLeft()
    {
        return -shiftX / getUnit();
    }

    /**
     * Get the bottom of the display.
     * 
     * @return The place, in units up.
     */
    double getBottom()
    {
        return shiftY / getUnit();
    }

    /**
     * Get the column of the place 0.
     * 
     * @return The column, in pixels.
     */
    double getOffsetX()
    {
        return shiftX;
    }

    /**
     * Get the line of the place 0.
     * 
     * @return The line, in pixels.
     */
    double getOffsetY()
    {
        return lines + shiftY;
    }

    /**
     * Tell whether a point of the display is on the map.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return <code>false</code> if it is beside it or without a map.
     */
    boolean contains(double x, double y)
    {
        return !Double.isNaN(inside) || find(x, y) >= 0;
    }

    /**
     * Get the altitude of the ground behind a point of the display.
     * 
     * @param x The column, in pixels, on the map.
     * @param y The line, in pixels, on the map.
     * @return The altitude, in meters.
     */
    double getAltitude(double x, double y)
    {
        if (!Double.isNaN(inside))
        {
            return inside;
        }
        final int found = find(x, y);
        return grounds[found].getAltitude(cameras[found].getPictureX(x), cameras[found].getPictureY(y));
    }

    /**
     * Find the panel behind a point of the display.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return The index of the panel, negative without one.
     */
    private int find(double x, double y)
    {
        for (int i = 0; i < PANELS; i++)
        {
            if (grounds[i] != null && cameras[i].isShown(0, 0)
                && grounds[i].contains(cameras[i].getPictureX(x), cameras[i].getPictureY(y)))
            {
                return i;
            }
        }
        return -1;
    }
}
