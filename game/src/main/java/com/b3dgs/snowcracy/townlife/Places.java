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
package com.b3dgs.snowcracy.townlife;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import com.b3dgs.snowcracy.town.StructureType;

/**
 * The buildings that suit a need.
 */
enum Places
{
    /** Where people sleep. */
    HOMES(StructureType.CHALETS, StructureType.RESIDENCE, StructureType.HOTEL),
    /** Where the coaches stop. */
    COACHES(StructureType.BUS_STATION),
    /** Where cars go. */
    DRIVES(StructureType.CAR_PARK, StructureType.GARAGE, StructureType.CHALETS, StructureType.RESIDENCE,
           StructureType.HOTEL),
    /** Where people arrive on foot. */
    ARRIVALS(StructureType.CAR_PARK, StructureType.GARAGE, StructureType.BUS_STATION),
    /** Where the lifts start. */
    LIFTS(StructureType.LIFT_STATION),
    /** Where people eat and drink. */
    MEALS(StructureType.RESTAURANT, StructureType.BAR, StructureType.HOTEL),
    /** Where people buy something. */
    SHOPS(StructureType.FOOD_SHOP, StructureType.SKI_RENTAL),
    /** Where people rent their skis or their snowboard. */
    RENTALS(StructureType.SKI_RENTAL),
    /** Where people learn to ski. */
    SCHOOL(StructureType.SKI_SCHOOL),
    /** Where people have fun. */
    LEISURE(StructureType.ICE_RINK, StructureType.POOL, StructureType.BAR, StructureType.CHURCH),
    /** Where goods are delivered. */
    DELIVERIES(StructureType.FOOD_SHOP, StructureType.RESTAURANT, StructureType.HOTEL, StructureType.BAR,
               StructureType.SKI_RENTAL),
    /** Any building. */
    ANY(StructureType.values());

    /** The buildings. */
    private final Set<StructureType> types;

    /**
     * Create the places.
     * 
     * @param types The buildings.
     */
    Places(StructureType... types)
    {
        this.types = EnumSet.copyOf(List.of(types));
    }

    /**
     * Tell whether a building suits.
     * 
     * @param type The building.
     * @return <code>true</code> if it does.
     */
    boolean contains(StructureType type)
    {
        return types.contains(type);
    }
}
