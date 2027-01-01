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
package com.b3dgs.snowcracy.town;

import java.util.Locale;

/**
 * What can stand in the town. The columns of the ground go down to the right on the display, the rows up to the right.
 */
public enum StructureType
{
    /** A few wooden houses. */
    CHALETS(1, 1, Service.BEDS),
    /** A large building of flats. */
    RESIDENCE(3, 2, Service.BEDS),
    /** A hotel. */
    HOTEL(2, 2, Service.BEDS),
    /** A restaurant. */
    RESTAURANT(1, 1, Service.MEALS),
    /** A bar. */
    BAR(1, 1, Service.LEISURE),
    /** A shop of food. */
    FOOD_SHOP(2, 1, Service.GROCERIES),
    /** A shop that rents skis. */
    SKI_RENTAL(1, 1, Service.RENTAL),
    /** The ski school. */
    SKI_SCHOOL(1, 1, Service.SCHOOL),
    /** An open car park. */
    CAR_PARK(2, 2, Service.PLACES),
    /** A car park on several floors. */
    GARAGE(2, 2, Service.PLACES),
    /** The station of the buses from the valley. */
    BUS_STATION(2, 1, Service.PLACES),
    /** An ice rink. */
    ICE_RINK(2, 2, Service.LEISURE),
    /** A swimming pool. */
    POOL(2, 2, Service.LEISURE),
    /** The garage of the snow groomers. */
    GROOMER_GARAGE(2, 1, Service.GROOMERS),
    /** The church, there from the start. */
    CHURCH(1, 1, null),
    /** The foot of the lifts, there from the start. */
    LIFT_STATION(3, 2, null);

    /** The columns it takes. */
    private final int width;
    /** The rows it takes. */
    private final int height;
    /** What it offers. */
    private final Service service;

    /**
     * Create a type.
     * 
     * @param width The columns it takes.
     * @param height The rows it takes.
     * @param service What it offers, <code>null</code> for what is there from the start and stays.
     */
    StructureType(int width, int height, Service service)
    {
        this.width = width;
        this.height = height;
        this.service = service;
    }

    /**
     * Get its name in the files, in lower case.
     * 
     * @return The name.
     */
    public String getName()
    {
        return name().toLowerCase(Locale.ENGLISH);
    }

    /**
     * Get the key of its text.
     * 
     * @return The key in the strings files.
     */
    public String getKey()
    {
        return "town." + getName();
    }

    /**
     * Get the columns it takes.
     * 
     * @return The columns.
     */
    public int getWidth()
    {
        return width;
    }

    /**
     * Get the rows it takes.
     * 
     * @return The rows.
     */
    public int getHeight()
    {
        return height;
    }

    /**
     * Get what it offers.
     * 
     * @return The service, <code>null</code> for a landmark.
     */
    public Service getService()
    {
        return service;
    }

    /**
     * Tell whether it is there from the start and stays: the player neither builds nor removes it.
     * 
     * @return <code>true</code> if it is.
     */
    public boolean isLandmark()
    {
        return service == null;
    }
}
