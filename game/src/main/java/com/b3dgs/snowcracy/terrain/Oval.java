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
package com.b3dgs.snowcracy.terrain;

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * An oval part of an area, in sides of the area.
 * 
 * @param u The place of its middle from left to right.
 * @param v The place of its middle from front to back.
 * @param width Half its width.
 * @param depth Half its depth.
 */
record Oval(double u, double v, double width, double depth)
{
    /**
     * Get the distance of a place from the middle.
     * 
     * @param placeU The place from left to right.
     * @param placeV The place from front to back.
     * @return The distance, 1 on the edge.
     */
    double getDistance(double placeU, double placeV)
    {
        return Maths.length((placeU - u) / width, (placeV - v) / depth);
    }
}
