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
package com.b3dgs.snowcracy.visitors;

/**
 * People who come and ski together, with the same level.
 */
public final class Party
{
    /** The part of the opinion that is left when somebody was hurt. */
    private static final double INJURY = 0.3;

    /** Its number, never given twice. */
    private final int number;
    /** Who they are. */
    private final PartyKind kind;
    /** The number of their name. */
    private final int name;
    /** How well they ski. */
    private final SkiLevel level;
    /** How many they are. */
    private final int size;
    /** Whether they rent their equipment. */
    private final boolean renting;
    /** What each one may spend a day, in Flakes. */
    private final int budget;
    /** The days they stay. */
    private final int days;
    /** The days that are over. */
    private int past;
    /** The opinions of these days, added. */
    private double opinions;
    /** The opinion of the current day, from 0 to 1. */
    private double today;
    /** What they complain about the most. */
    private Reason reason = Reason.NONE;
    /** Whether they went home. */
    private boolean gone;
    /** Whether somebody was hurt today. */
    private boolean hurt;

    /**
     * Create a party.
     * 
     * @param number Its number, never given twice.
     * @param kind Who they are.
     * @param name The number of their name.
     * @param level How well they ski.
     * @param size How many they are.
     * @param renting Whether they rent their equipment.
     * @param budget What each one may spend a day, in Flakes.
     * @param days The days they stay.
     */
    Party(int number, PartyKind kind, int name, SkiLevel level, int size, boolean renting, int budget, int days)
    {
        super();
        this.number = number;
        this.kind = kind;
        this.name = name;
        this.level = level;
        this.size = size;
        this.renting = renting;
        this.budget = budget;
        this.days = days;
    }

    /**
     * Take the opinion of the current day.
     * 
     * @param opinion The opinion, from 0 to 1.
     * @param complaint What they complain about the most.
     */
    void setToday(double opinion, Reason complaint)
    {
        today = hurt ? opinion * INJURY : opinion;
        reason = hurt ? Reason.ACCIDENT : complaint;
    }

    /**
     * Take an accident.
     */
    void hurt()
    {
        if (!hurt)
        {
            hurt = true;
            setToday(today, Reason.ACCIDENT);
        }
    }

    /**
     * End the current day.
     * 
     * @return <code>true</code> if they go home.
     */
    boolean end()
    {
        opinions += today;
        past++;
        hurt = false;
        gone = past >= days;
        return gone;
    }

    /**
     * Go home before the end of the stay, when the winter is over.
     */
    void leave()
    {
        gone = true;
    }

    /**
     * Tell whether they went home.
     * 
     * @return <code>true</code> if they did.
     */
    public boolean isGone()
    {
        return gone;
    }

    /**
     * Get what they think of their stay until now, the current day included unless they left.
     * 
     * @return The opinion, from 0 to 1.
     */
    public double getSatisfaction()
    {
        return gone && past > 0 ? opinions / past : (opinions + today) / (past + 1);
    }

    /**
     * Get what they complain about the most.
     * 
     * @return The reason.
     */
    public Reason getReason()
    {
        return reason;
    }

    /**
     * Get its number.
     * 
     * @return The number, never given twice.
     */
    public int getNumber()
    {
        return number;
    }

    /**
     * Get who they are.
     * 
     * @return The kind.
     */
    public PartyKind getKind()
    {
        return kind;
    }

    /**
     * Get the number of their name.
     * 
     * @return The number, less than {@link Visitors#NAMES}.
     */
    public int getName()
    {
        return name;
    }

    /**
     * Get how well they ski.
     * 
     * @return The level.
     */
    public SkiLevel getLevel()
    {
        return level;
    }

    /**
     * Get how many they are.
     * 
     * @return The people.
     */
    public int getSize()
    {
        return size;
    }

    /**
     * Tell whether they rent their equipment.
     * 
     * @return <code>true</code> if they do, <code>false</code> if they have their own.
     */
    public boolean isRenting()
    {
        return renting;
    }

    /**
     * Get what each one may spend.
     * 
     * @return The budget of a day, in Flakes.
     */
    public int getBudget()
    {
        return budget;
    }

    /**
     * Get how long they stay.
     * 
     * @return The days.
     */
    public int getDays()
    {
        return days;
    }

    /**
     * Get the day of their stay.
     * 
     * @return The day, 1 for the first one.
     */
    public int getDay()
    {
        return Math.min(past + 1, days);
    }
}
