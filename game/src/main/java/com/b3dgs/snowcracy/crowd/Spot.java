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
package com.b3dgs.snowcracy.crowd;

import com.b3dgs.snowcracy.resort.LiftFamily;

/**
 * Where a skier is on the picture of the map, filled again and again so that nothing is created for each frame.
 */
final class Spot
{
    /** The column, in pixels of the picture. */
    double x;
    /** The line, in pixels of the picture. */
    double y;
    /** Added to the column, in units of the marks of the map. */
    double sideX;
    /** Added to the line, in units of the marks of the map. */
    double sideY;
    /** Whether it goes to the right. */
    boolean right;
    /** Whether it is seen, not behind the mountain. */
    boolean seen;
    /** Whether it waits, standing. */
    boolean waiting;
    /** The family of the lift it is on, <code>null</code> on the snow. */
    LiftFamily family;

    /**
     * Create a place.
     */
    Spot()
    {
        super();
    }
}
