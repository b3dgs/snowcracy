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

/**
 * Something painted in the towns.
 * 
 * @param kind What it is.
 * @param x The column of the middle of its foot, in pixels.
 * @param y The line of its foot, in pixels.
 * @param scale Its size, in pixels for a pixel of its drawing.
 * @param shape A random share for its shape, from 0 to 1.
 * @param look A random share for its colors, from 0 to 1.
 * @param altitude The altitude of its foot, in meters.
 * @param snowy <code>true</code> with snow on it.
 */
record TownItem(Kind kind,
                double x,
                double y,
                double scale,
                double shape,
                double look,
                double altitude,
                boolean snowy)
{
    /**
     * What it is.
     */
    enum Kind
    {
        /** A small house of wood. */
        CHALET,
        /** A hotel or a block of flats. */
        RESIDENCE,
        /** The church. */
        CHURCH,
        /** The lift station of the town. */
        STATION,
        /** The car park. */
        CAR_PARK,
        /** A tree beside a chalet. */
        TREE
    }
}
