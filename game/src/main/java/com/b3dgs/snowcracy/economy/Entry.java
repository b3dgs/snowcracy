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
package com.b3dgs.snowcracy.economy;

/**
 * Why money comes or goes.
 */
public enum Entry
{
    /** The lift passes the visitors buy. */
    PASSES("budget.passes", true),
    /** What the cross-country skiers pay to use the trails. */
    TRAILS("budget.trails", true),
    /** What the visitors spend in the shops. */
    SHOPS("budget.shops", true),
    /** What they pay to rent skis and snowboards. */
    RENTALS("budget.rentals", true),
    /** What they pay for the lessons of the ski school. */
    LESSONS("budget.lessons", true),
    /** What the owners of the beds pay to the resort. */
    RENTS("budget.rents", true),
    /** What the events bring. */
    GAINS("budget.gains", true),
    /** The people hired for the winter. */
    STAFF("budget.staff", false),
    /** The shuttles from the car parks to the lifts. */
    SHUTTLES("budget.shuttles", false),
    /** The power of the open lifts. */
    LIFTS("budget.lifts", false),
    /** The machines that groom the open runs. */
    RUNS("budget.runs", false),
    /** The charges of the blasting lines. */
    BLASTS("budget.blasts", false),
    /** The water and the electricity of the snow cannons. */
    SNOW("budget.snow", false),
    /** The upkeep of all that is built. */
    UPKEEP("budget.upkeep", false),
    /** The repairs and the overhauls of the lifts. */
    REPAIRS("budget.repairs", false),
    /** The offices of the resort. */
    OFFICES("budget.offices", false),
    /** What the player pays for the events. */
    EVENTS("budget.events", false),
    /** The new lifts, runs, snow cannons, buildings and groomers. */
    WORKS("budget.works", false),
    /** The resorts bought. */
    RESORTS("budget.resorts", false),
    /** What the owners of the resorts merged keep. */
    PARTNERS("budget.partners", false),
    /** The money the bank lends. */
    BORROWED("budget.borrowed", true),
    /** The interest of the loans. */
    INTEREST("budget.interest", false),
    /** The loans paid back. */
    REPAID("budget.repaid", false);

    /** The key of its text. */
    private final String key;
    /** Whether money comes. */
    private final boolean income;

    /**
     * Create an entry.
     * 
     * @param key The key of its text.
     * @param income Whether money comes.
     */
    Entry(String key, boolean income)
    {
        this.key = key;
        this.income = income;
    }

    /**
     * Get the key of its text.
     * 
     * @return The key.
     */
    public String getKey()
    {
        return key;
    }

    /**
     * Tell whether money comes.
     * 
     * @return <code>true</code> if it does, <code>false</code> if it goes.
     */
    public boolean isIncome()
    {
        return income;
    }
}
