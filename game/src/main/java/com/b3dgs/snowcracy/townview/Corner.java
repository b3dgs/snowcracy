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

import java.util.EnumMap;
import java.util.Map;

import com.b3dgs.snowcracy.town.StructureType;

/**
 * A place beside a building where somebody may rest: nothing of the picture of the building is before it.
 * 
 * @param x The place along the columns, in meters from the first one of the building.
 * @param y The place along the rows, in meters from the first one of the building.
 * @param side The side looked at, from 0 to 3.
 * @param seated Whether it is a seat.
 */
record Corner(double x, double y, int side, boolean seated)
{
    /** The meters of a cell. */
    static final double CELL = 10;
    // CHECKSTYLE OFF: MagicNumber (the places on the pictures, given by their script)
    /** The middle of the ice along the columns, in meters. */
    static final double ICE_X = 9.5;
    /** The middle of the ice along the rows. */
    static final double ICE_Y = 8;
    /** How far the skaters go along the columns, from the middle. */
    static final double ICE_WIDTH = 7;
    /** How far they go along the rows. */
    static final double ICE_HEIGHT = 4.6;
    /** No place. */
    private static final Corner[] NONE = new Corner[0];
    /** The places of each building. */
    private static final Map<StructureType, Corner[]> ALL = new EnumMap<>(StructureType.class);
    /** Those of the hotel. */
    private static final Corner[] HOTEL =
    {
        stand(8.6, 2.2, 0),
        stand(9.4, 1.9, 2),
        stand(17.6, 11, 0),
        stand(17.9, 10, 1)
    };
    /** Those of the restaurant. */
    private static final Corner[] RESTAURANT =
    {
        sit(5.6, 2.1, 2),
        sit(4.7, 1.8, 1),
        sit(8.2, 3.4, 2),
        sit(2.3, 1, 1),
        stand(4, 0.9, 1),
        stand(9.4, 2.6, 2)
    };
    /** Those of the bar. */
    private static final Corner[] BAR =
    {
        stand(3.8, 4.6, 0),
        stand(8.7, 2.9, 2),
        stand(7.1, 2, 0),
        stand(4, 1.4, 0),
        stand(5.8, 1, 2),
        stand(1.1, 2, 0)
    };
    /** Those of the food shop. */
    private static final Corner[] FOOD_SHOP =
    {
        stand(9.6, 2.4, 1),
        stand(12.6, 1.4, 0),
        stand(13.5, 1.5, 2),
        stand(16.6, 1.6, 2)
    };
    /** Those of the ski rental. */
    private static final Corner[] SKI_RENTAL =
    {
        stand(6.2, 1.4, 1),
        stand(7, 1.6, 2),
        stand(4.4, 1.6, 1)
    };
    /** Those of the ski school. */
    private static final Corner[] SKI_SCHOOL =
    {
        stand(0.5, 6.8, 1),
        stand(0.5, 4.6, 1),
        stand(4.2, 4.8, 0),
        stand(5.4, 1.5, 0),
        stand(3, 1.2, 0),
        stand(6.4, 1.2, 2)
    };
    /** Those of the car park. */
    private static final Corner[] CAR_PARK =
    {
        stand(8.6, 7, 0),
        stand(15.4, 8.8, 2),
        stand(4, 8, 0),
        stand(11.5, 7.4, 2)
    };
    /** Those of the bus station. */
    private static final Corner[] BUS_STATION =
    {
        sit(11, 2, 3),
        sit(14.8, 2, 3),
        stand(7.4, 1.8, 3),
        stand(12.6, 1.5, 3),
        stand(8, 1.2, 1),
        stand(15.8, 1.6, 2)
    };
    /** Those of the ice rink. */
    private static final Corner[] ICE_RINK =
    {
        sit(16.7, 14.9, 3),
        stand(10.3, 15.6, 3)
    };
    /** Those of the pool. */
    private static final Corner[] POOL =
    {
        stand(10.6, 1.4, 2),
        stand(14, 3, 2),
        stand(13.6, 5.2, 3)
    };
    /** Those of the lift station. */
    private static final Corner[] LIFT_STATION =
    {
        stand(12.2, 2.2, 1),
        stand(10.4, 1.8, 1),
        stand(14.6, 2.6, 1),
        stand(22.6, 2.6, 1),
        stand(2.4, 2.6, 0),
        stand(6, 1.9, 1),
        stand(26.8, 8, 2),
        stand(27.4, 12.6, 2)
    };
    // CHECKSTYLE ON: MagicNumber

    static
    {
        ALL.put(StructureType.HOTEL, HOTEL);
        ALL.put(StructureType.RESTAURANT, RESTAURANT);
        ALL.put(StructureType.BAR, BAR);
        ALL.put(StructureType.FOOD_SHOP, FOOD_SHOP);
        ALL.put(StructureType.SKI_RENTAL, SKI_RENTAL);
        ALL.put(StructureType.SKI_SCHOOL, SKI_SCHOOL);
        ALL.put(StructureType.CAR_PARK, CAR_PARK);
        ALL.put(StructureType.BUS_STATION, BUS_STATION);
        ALL.put(StructureType.ICE_RINK, ICE_RINK);
        ALL.put(StructureType.POOL, POOL);
        ALL.put(StructureType.LIFT_STATION, LIFT_STATION);
    }

    /**
     * Get the places of a building.
     * 
     * @param type The building.
     * @return The places, not to be changed.
     */
    static Corner[] get(StructureType type)
    {
        return ALL.getOrDefault(type, NONE);
    }

    /**
     * Create a place to stand.
     * 
     * @param x The place along the columns, in meters.
     * @param y The place along the rows, in meters.
     * @param side The side looked at, from 0 to 3.
     * @return The place.
     */
    private static Corner stand(double x, double y, int side)
    {
        return new Corner(x, y, side, false);
    }

    /**
     * Create a seat.
     * 
     * @param x The place along the columns, in meters.
     * @param y The place along the rows, in meters.
     * @param side The side looked at, from 0 to 3.
     * @return The place.
     */
    private static Corner sit(double x, double y, int side)
    {
        return new Corner(x, y, side, true);
    }
}
