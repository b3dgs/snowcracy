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
import com.b3dgs.snowcracy.road.RoadDay;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.visitors.Attendance;

/**
 * What happened in a winter.
 */
public final class WinterReport
{
    /** The name of the days with open runs in a saved game. */
    private static final String OPEN_KEY = "openDays";
    /** The name of the days without in a saved game. */
    private static final String CLOSED_KEY = "closedDays";
    /** The name of the snow in town in a saved game. */
    private static final String TOWN_KEY = "townDepth";
    /** The name of the snow at the top in a saved game. */
    private static final String TOP_KEY = "topDepth";
    /** The name of the water used in a saved game. */
    private static final String WATER_KEY = "water";
    /** The name of the electricity used in a saved game. */
    private static final String ENERGY_KEY = "energy";
    /** The name of the accounts in a saved game. */
    private static final String ACCOUNTS_KEY = "accounts";
    /** The name of the breakdowns. */
    private static final String BREAKDOWNS_KEY = "breakdowns";
    /** The name of the days lost to repairs. */
    private static final String REPAIR_KEY = "repairDays";
    /** The name of the days without staff. */
    private static final String UNSTAFFED_KEY = "unstaffedDays";
    /** The name of the people who turned back. */
    private static final String TURNED_KEY = "turned";
    /** The name of those without a place. */
    private static final String REFUSED_KEY = "refused";

    /** The name of the cross-country skiers. */
    private static final String GLIDERS_KEY = "gliders";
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
    /** The breakdowns of the lifts. */
    private int breakdowns;
    /** The days of repair, added over the lifts. */
    private int repairDays;
    /** The days the lifts were closed without staff, all lifts together. */
    private int unstaffedDays;
    /** The people who turned back because of the queue on the road. */
    private int turned;
    /** Those who found no place to park. */
    private int refused;
    /** The days of cross-country skiing, added over the skiers. */
    private int gliders;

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
     * Write the report for a saved game.
     * 
     * @param file Where to write.
     */
    void write(StateWriter file)
    {
        file.put(OPEN_KEY, openDays);
        file.put(CLOSED_KEY, closedDays);
        file.put(TOWN_KEY, townDepth);
        file.put(TOP_KEY, topDepth);
        file.put(WATER_KEY, water);
        file.put(ENERGY_KEY, energy);
        file.put(BREAKDOWNS_KEY, breakdowns);
        file.put(REPAIR_KEY, repairDays);
        file.put(UNSTAFFED_KEY, unstaffedDays);
        file.put(TURNED_KEY, turned);
        file.put(REFUSED_KEY, refused);
        file.put(GLIDERS_KEY, gliders);
        if (accounts != null)
        {
            file.putPart(ACCOUNTS_KEY, accounts::write);
        }
    }

    /**
     * Read the report again from a saved game.
     * 
     * @param file What was written.
     * @throws IllegalArgumentException If it does not fit.
     */
    void read(StateReader file)
    {
        openDays = file.getInt(OPEN_KEY, 0);
        closedDays = file.getInt(CLOSED_KEY, 0);
        townDepth = file.getDouble(TOWN_KEY, 0);
        topDepth = file.getDouble(TOP_KEY, 0);
        water = file.getDouble(WATER_KEY, 0);
        energy = file.getDouble(ENERGY_KEY, 0);
        breakdowns = file.getInt(BREAKDOWNS_KEY, 0);
        repairDays = file.getInt(REPAIR_KEY, 0);
        unstaffedDays = file.getInt(UNSTAFFED_KEY, 0);
        turned = file.getInt(TURNED_KEY, 0);
        refused = file.getInt(REFUSED_KEY, 0);
        gliders = file.getInt(GLIDERS_KEY, 0);
        accounts = file.has(ACCOUNTS_KEY) ? Ledger.read(file.getPart(ACCOUNTS_KEY)) : null;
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

    /**
     * Count a day of the lifts.
     * 
     * @param broken The lifts that broke down on this day.
     * @param stopped The lifts under repair, those included.
     */
    void addRepairs(int broken, int stopped)
    {
        breakdowns += broken;
        repairDays += stopped;
    }

    /**
     * Get the breakdowns of the lifts.
     * 
     * @return Their number.
     */
    public int getBreakdowns()
    {
        return breakdowns;
    }

    /**
     * Get the days the repairs took.
     * 
     * @return The days, added over the lifts.
     */
    public int getRepairDays()
    {
        return repairDays;
    }

    /**
     * Count those who wanted to come today and could not.
     * 
     * @param day What the road was.
     */
    void addAway(RoadDay day)
    {
        turned += day.turned();
        refused += day.refused();
    }

    /**
     * Count the cross-country skiers of a day.
     * 
     * @param people The people.
     */
    void addGliders(int people)
    {
        gliders += people;
    }

    /**
     * Get the days of cross-country skiing, added over the skiers.
     * 
     * @return The days.
     */
    public int getGliders()
    {
        return gliders;
    }

    /**
     * Get the people who turned back because of the queue on the road.
     * 
     * @return The people, those of each day added.
     */
    public int getTurned()
    {
        return turned;
    }

    /**
     * Get the people who found no place to park.
     * 
     * @return The people, those of each day added.
     */
    public int getRefused()
    {
        return refused;
    }

    /**
     * Count the lifts closed without staff on a day.
     * 
     * @param lifts The count of lifts.
     */
    void addUnstaffed(int lifts)
    {
        unstaffedDays += lifts;
    }

    /**
     * Get the days the lifts were closed without staff.
     * 
     * @return The days, all lifts together.
     */
    public int getUnstaffedDays()
    {
        return unstaffedDays;
    }
}
