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

import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.calendar.Period;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * Whether the resort can go on. Once the money is under 0, the bank waits until the end of a winter, late enough to
 * earn money again. A resort still in debt then is bankrupt, for good.
 */
public final class Solvency
{
    /** The days out of debt after which the bank forgets it. */
    static final int SAFE = 30;
    /** The days before the last one when the bank warns again. */
    static final int REMINDER = 30;
    /** The name of the day the bank decides in a saved game. */
    private static final String DEADLINE_KEY = "deadline";
    /** The name of the days out of debt in a saved game. */
    private static final String SAFE_KEY = "safe";
    /** The name of the end in a saved game. */
    private static final String BANKRUPT_KEY = "bankrupt";

    /** The least days the bank waits. */
    private final int patience;
    /** The day the bank decides, 0 when it waits for nothing. */
    private int deadline;
    /** The days out of debt while the bank still waits. */
    private int calm;
    /** Whether the resort is closed. */
    private boolean bankrupt;

    /**
     * Create without debt.
     * 
     * @param patience The least days the bank waits.
     */
    Solvency(double patience)
    {
        super();
        this.patience = (int) Math.round(patience);
    }

    /**
     * Follow the money of a day.
     * 
     * @param date The day.
     * @param cash The money, in Flakes.
     * @param winter The winter season.
     * @return <code>true</code> if the player has to know: the bank starts to wait, soon stops to, or closes the
     *         resort.
     */
    public boolean follow(GameDate date, long cash, Period winter)
    {
        final boolean told;
        if (bankrupt)
        {
            told = false;
        }
        else if (cash >= 0)
        {
            told = false;
            recover(date);
        }
        else if (deadline == 0)
        {
            told = true;
            deadline = findDeadline(date, winter);
        }
        else
        {
            calm = 0;
            bankrupt = date.number() >= deadline;
            told = bankrupt || deadline - date.number() == REMINDER;
        }
        return told;
    }

    /**
     * Forget the debt after some days without any: a resort that falls again at once does not win another year.
     * 
     * @param date The day.
     */
    private void recover(GameDate date)
    {
        if (deadline > 0)
        {
            calm++;
            if (calm >= SAFE || date.number() >= deadline)
            {
                deadline = 0;
                calm = 0;
            }
        }
    }

    /**
     * Find the first end of a winter that leaves enough days.
     * 
     * @param date The day.
     * @param winter The winter season.
     * @return The day after this winter.
     */
    private int findDeadline(GameDate date, Period winter)
    {
        GameDate day = date.plus(Math.max(1, patience));
        while (!winter.isOver(day))
        {
            day = day.plus(1);
        }
        return day.number();
    }

    /**
     * Get the last day to be out of debt.
     * 
     * @return The day, <code>null</code> when the bank waits for nothing.
     */
    public GameDate getLastDay()
    {
        return deadline == 0 ? null : new GameDate(deadline - 1);
    }

    /**
     * Tell whether the bank closed the resort.
     * 
     * @return <code>true</code> if the game is lost.
     */
    public boolean isBankrupt()
    {
        return bankrupt;
    }

    /**
     * Write the state for a saved game.
     * 
     * @param file Where to write.
     */
    void write(StateWriter file)
    {
        file.put(DEADLINE_KEY, deadline);
        file.put(SAFE_KEY, calm);
        file.put(BANKRUPT_KEY, bankrupt);
    }

    /**
     * Read the state again from a saved game.
     * 
     * @param file What was written.
     */
    void read(StateReader file)
    {
        deadline = Math.max(0, file.getInt(DEADLINE_KEY, 0));
        calm = file.getInt(SAFE_KEY, 0);
        bankrupt = file.getBoolean(BANKRUPT_KEY, false);
    }
}
