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
package com.b3dgs.snowcracy.season;

import com.b3dgs.snowcracy.economy.Ledger;
import com.b3dgs.snowcracy.visitors.Attendance;

/**
 * What happened in a winter.
 */
public final class WinterReport
{
    /** The visitors. */
    private final Attendance attendance;
    /** The money of the season, <code>null</code> before its end. */
    private Ledger accounts;
    /** The days with an open run. */
    private int openDays;
    /** The days without one. */
    private int closedDays;
    /** The deepest snow in the town, in centimeters. */
    private double townDepth;
    /** The deepest snow at the top, in centimeters. */
    private double topDepth;
    /** The water the snow cannons used, in cubic meters. */
    private double water;
    /** The electricity they used, in kilowatt hours. */
    private double energy;

    /**
     * Create the report of a winter that starts.
     * 
     * @param attendance The visitors of this winter, counted elsewhere.
     */
    WinterReport(Attendance attendance)
    {
        super();
        this.attendance = attendance;
    }

    /**
     * Get the visitors of the winter.
     * 
     * @return Those who went home.
     */
    public Attendance getAttendance()
    {
        return attendance;
    }

    /**
     * Add a day.
     * 
     * @param open Whether a run was open.
     * @param town The snow in the town, in centimeters.
     * @param top The snow at the top, in centimeters.
     */
    void add(boolean open, double town, double top)
    {
        if (open)
        {
            openDays++;
        }
        else
        {
            closedDays++;
        }
        townDepth = Math.max(townDepth, town);
        topDepth = Math.max(topDepth, top);
    }

    /**
     * Take the money of the season that ends.
     * 
     * @param season The accounts.
     */
    void setAccounts(Ledger season)
    {
        accounts = season;
    }

    /**
     * Get the money of the season.
     * 
     * @return The accounts, <code>null</code> before the end of the winter.
     */
    public Ledger getAccounts()
    {
        return accounts;
    }

    /**
     * Take what the snow cannons used.
     * 
     * @param used The water, in cubic meters.
     * @param electricity The electricity, in kilowatt hours.
     */
    void setSnowmaking(double used, double electricity)
    {
        water = used;
        energy = electricity;
    }

    /**
     * Get the water the snow cannons used.
     * 
     * @return The water, in cubic meters.
     */
    public double getWater()
    {
        return water;
    }

    /**
     * Get the electricity the snow cannons used.
     * 
     * @return The electricity, in kilowatt hours.
     */
    public double getEnergy()
    {
        return energy;
    }

    /**
     * Get the days with an open run.
     * 
     * @return The count.
     */
    public int getOpenDays()
    {
        return openDays;
    }

    /**
     * Get all the days of the winter.
     * 
     * @return The count.
     */
    public int getDays()
    {
        return openDays + closedDays;
    }

    /**
     * Get the deepest snow in the town.
     * 
     * @return The depth, in centimeters.
     */
    public double getTownDepth()
    {
        return townDepth;
    }

    /**
     * Get the deepest snow at the top.
     * 
     * @return The depth, in centimeters.
     */
    public double getTopDepth()
    {
        return topDepth;
    }
}
