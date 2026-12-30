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

import com.b3dgs.snowcracy.town.StructureType;

/**
 * The top of a chimney, a fire or a warm bath: where smoke or steam comes from.
 * 
 * @param x The place along the columns, in meters from the first one of the building.
 * @param y The place along the rows, in meters from the first one of the building.
 * @param z The height, in meters.
 * @param steam Whether it is a fire or a bath, that smokes in any weather.
 */
record Chimney(double x, double y, double z, boolean steam)
{
    /** No chimney. */
    private static final Chimney[] NONE = new Chimney[0];
    // CHECKSTYLE OFF: MagicNumber (the places on the pictures, given by their script)
    /** Those of the chalets. */
    private static final Chimney[] CHALETS =
    {
        new Chimney(7.2, 7.4, 8, false)
    };
    /** Those of the flats. */
    private static final Chimney[] RESIDENCE =
    {
        new Chimney(8, 13.6, 18.8, false), new Chimney(24, 13.6, 18.8, false)
    };
    /** Those of the hotel. */
    private static final Chimney[] HOTEL =
    {
        new Chimney(6, 13, 18, false)
    };
    /** The one of the restaurant. */
    private static final Chimney[] RESTAURANT =
    {
        new Chimney(4.4, 8.4, 6.4, false)
    };
    /** The fire of the bar. */
    private static final Chimney[] BAR =
    {
        new Chimney(2.6, 2.6, 1, true)
    };
    /** The baths of the pool. */
    private static final Chimney[] POOL =
    {
        new Chimney(4.6, 3.2, 0.3, true), new Chimney(8.4, 3, 0.3, true)
    };
    // CHECKSTYLE ON: MagicNumber

    /**
     * Get the chimneys of a building.
     * 
     * @param type The building.
     * @return The chimneys, not to be changed.
     */
    static Chimney[] get(StructureType type)
    {
        return switch (type)
        {
            case CHALETS -> CHALETS;
            case RESIDENCE -> RESIDENCE;
            case HOTEL -> HOTEL;
            case RESTAURANT -> RESTAURANT;
            case BAR -> BAR;
            case POOL -> POOL;
            default -> NONE;
        };
    }
}
