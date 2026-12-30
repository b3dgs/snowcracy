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
package com.b3dgs.snowcracy.townview;

import com.b3dgs.snowcracy.townlife.Spot;

/**
 * Something alive to draw in a frame, used again in the next ones.
 */
final class Figure
{
    /** The depth of its cell: the farthest first. */
    private int depth;
    /** The depth in its cell. */
    private double order;
    /** The column, in cells. */
    private double x;
    /** The row, in cells. */
    private double y;
    /** The picture. */
    private int frame;
    /** How opaque it is, from 0 to 1. */
    private float alpha;
    /** The number of the direction of its lights, less than 0 without any. */
    private int lights;
    /** How far from its middle its lights are along the columns, in cells. */
    private double lightX;
    /** The same along the rows. */
    private double lightY;
    /** Whether it has a beacon. */
    private boolean beacon;

    /**
     * Create a figure.
     */
    Figure()
    {
        super();
    }

    /**
     * Set what is drawn, without any light.
     * 
     * @param spot The place.
     * @param cell The depth of its cell.
     * @param picture The picture.
     * @param opacity How opaque it is, from 0 to 1.
     */
    void set(Spot spot, int cell, int picture, double opacity)
    {
        x = spot.getX();
        y = spot.getY();
        depth = cell;
        order = x - y;
        frame = picture;
        alpha = (float) opacity;
        lights = -1;
        beacon = false;
    }

    /**
     * Add the lights of a vehicle.
     * 
     * @param turn The number of its direction.
     * @param alongX How far from its middle they are along the columns, in cells.
     * @param alongY The same along the rows.
     * @param flashing Whether it has a beacon.
     */
    void setLights(int turn, double alongX, double alongY, boolean flashing)
    {
        lights = turn;
        lightX = alongX;
        lightY = alongY;
        beacon = flashing;
    }

    /**
     * Tell whether it is drawn after another one.
     * 
     * @param other The other one.
     * @return <code>true</code> if it is nearer.
     */
    boolean isAfter(Figure other)
    {
        return depth == other.depth ? order > other.order : depth > other.depth;
    }

    /**
     * Get the depth of its cell.
     * 
     * @return The depth, the farthest first.
     */
    int getDepth()
    {
        return depth;
    }

    /**
     * Get the column.
     * 
     * @return The column, in cells.
     */
    double getX()
    {
        return x;
    }

    /**
     * Get the row.
     * 
     * @return The row, in cells.
     */
    double getY()
    {
        return y;
    }

    /**
     * Get the picture.
     * 
     * @return The index of the picture.
     */
    int getFrame()
    {
        return frame;
    }

    /**
     * Get how opaque it is.
     * 
     * @return From 0 to 1.
     */
    float getAlpha()
    {
        return alpha;
    }

    /**
     * Get the lights.
     * 
     * @return The number of their direction, less than 0 without any.
     */
    int getLights()
    {
        return lights;
    }

    /**
     * Get how far the lights are along the columns.
     * 
     * @return The distance from the middle, in cells.
     */
    double getLightX()
    {
        return lightX;
    }

    /**
     * Get how far the lights are along the rows.
     * 
     * @return The distance from the middle, in cells.
     */
    double getLightY()
    {
        return lightY;
    }

    /**
     * Tell whether it has a beacon.
     * 
     * @return <code>true</code> for a plough.
     */
    boolean isBeacon()
    {
        return beacon;
    }
}
