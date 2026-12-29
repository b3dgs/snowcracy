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
package com.b3dgs.snowcracy.resort;

/**
 * A place where lifts and runs start and end.
 * 
 * @param x The place from left to right, in meters.
 * @param y The place from front to back, in meters.
 * @param altitude The altitude, in meters.
 */
public record Station(double x, double y, double altitude)
{
    /**
     * Get the place of the station.
     * 
     * @return The place.
     */
    public GroundPoint getPoint()
    {
        return new GroundPoint(x, y);
    }
}
