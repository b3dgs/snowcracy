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
 * Where and how a shape is drawn.
 * 
 * @param x The column of the origin of the shape, in pixels.
 * @param y The line of the origin of the shape, in pixels.
 * @param scale The pixels for a unit of the shape.
 * @param cos The cosine of its turn.
 * @param sin The sine of its turn, clockwise on the picture.
 */
record Placement(double x, double y, double scale, double cos, double sin)
{
    /** Leaves a shape as it is. */
    static final Placement NONE = at(0, 0, 1);

    /**
     * Place a shape.
     * 
     * @param x The column of its origin, in pixels.
     * @param y The line of its origin, in pixels.
     * @param scale The pixels for a unit of the shape.
     * @return The placement.
     */
    static Placement at(double x, double y, double scale)
    {
        return new Placement(x, y, scale, 1, 0);
    }

    /**
     * Place a turned shape.
     * 
     * @param x The column of its origin, in pixels.
     * @param y The line of its origin, in pixels.
     * @param scale The pixels for a unit of the shape.
     * @param angle Its turn, in radians, clockwise on the picture.
     * @return The placement.
     */
    static Placement turned(double x, double y, double scale, double angle)
    {
        return new Placement(x, y, scale, Maths.cos(angle), Maths.sin(angle));
    }

    /**
     * Move it in its own direction.
     * 
     * @param right The pixels along the shape.
     * @param down The pixels under the shape.
     * @return The placement.
     */
    Placement move(double right, double down)
    {
        return new Placement(x + right * cos - down * sin, y + right * sin + down * cos, scale, cos, sin);
    }

    /**
     * Get the column of a point.
     * 
     * @param outline The shape.
     * @param index The index of the point.
     * @return The column, in pixels.
     */
    double getX(Outline outline, int index)
    {
        return x + scale * (outline.getX(index) * cos - outline.getY(index) * sin);
    }

    /**
     * Get the line of a point.
     * 
     * @param outline The shape.
     * @param index The index of the point.
     * @return The line, in pixels.
     */
    double getY(Outline outline, int index)
    {
        return y + scale * (outline.getX(index) * sin + outline.getY(index) * cos);
    }
}
