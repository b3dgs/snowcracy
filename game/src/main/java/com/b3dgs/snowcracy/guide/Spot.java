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
package com.b3dgs.snowcracy.guide;

/**
 * The place of something on the display.
 * 
 * @param x The first column, in pixels.
 * @param y The first line, in pixels.
 * @param width The width, in pixels.
 * @param height The height, in pixels.
 */
public record Spot(double x, double y, double width, double height)
{
    /**
     * Create a place.
     * 
     * @param x The first column, in pixels.
     * @param y The first line, in pixels.
     * @param width The width, in pixels.
     * @param height The height, in pixels.
     * @return The place.
     */
    public static Spot of(double x, double y, double width, double height)
    {
        return new Spot(x, y, width, height);
    }

    /**
     * Get the middle of the columns.
     * 
     * @return The column, in pixels.
     */
    public double getMiddleX()
    {
        return x + width / 2;
    }

    /**
     * Get the middle of the lines.
     * 
     * @return The line, in pixels.
     */
    public double getMiddleY()
    {
        return y + height / 2;
    }
}
