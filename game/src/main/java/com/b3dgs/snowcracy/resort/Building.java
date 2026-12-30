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
 * A building of the town or of a hamlet.
 * 
 * @param kind What it is.
 * @param x The place from left to right, in meters.
 * @param y The place from front to back, in meters.
 * @param size Its size against an average one.
 * @param shape A random share for its shape, from 0 to 1.
 * @param look A random share for its colors, from 0 to 1.
 * @param beds The beds of the town from which it is there, 0 for one that is always there.
 */
public record Building(Kind kind, double x, double y, double size, double shape, double look, int beds)
{
    /**
     * The kinds of buildings.
     */
    public enum Kind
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
        CAR_PARK
    }
}
