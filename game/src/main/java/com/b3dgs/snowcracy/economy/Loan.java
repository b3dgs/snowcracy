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
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * What the resort owes to the bank. A part is paid back each day with the interest, always the same one: what is paid
 * back sooner ends the loan sooner.
 */
public final class Loan
{
    /** The name of what is left to pay in a saved game. */
    private static final String OWED_KEY = "owed";
    /** The name of what is paid back each day in a saved game. */
    private static final String DAILY_KEY = "daily";

    /** What the bank asks. */
    private final LoanRules rules;
    /** What is left to pay, in Flakes. */
    private long owed;
    /** What is paid back each day, in Flakes. */
    private double daily;

    /**
     * Create the loan: nothing is borrowed.
     * 
     * @param rules What the bank asks.
     */
    Loan(LoanRules rules)
    {
        super();
        this.rules = rules;
    }

    /**
     * Get what is left to pay.
     * 
     * @return The amount without the interest to come, in Flakes.
     */
    public long getOwed()
    {
        return owed;
    }

    /**
     * Get what a day costs, with the interest.
     * 
     * @return The amount, in Flakes.
     */
    public long getDay()
    {
        return getInterest() + getPart();
    }

    /**
     * Get the interest of a day.
     * 
     * @return The amount, in Flakes.
     */
    long getInterest()
    {
        return Math.round(owed * rules.interest() / GameDate.YEAR);
    }

    /**
     * Get what is paid back in a day.
     * 
     * @return The amount, in Flakes.
     */
    long getPart()
    {
        return Math.min(owed, Math.round(Math.ceil(daily)));
    }

    /**
     * Get what is borrowed at once.
     * 
     * @return The amount, in Flakes.
     */
    public long getStep()
    {
        return Math.round(rules.step());
    }

    /**
     * Get what is paid back at once.
     * 
     * @return The amount, in Flakes, 0 with nothing to pay.
     */
    public long getReturn()
    {
        return Math.min(owed, getStep());
    }

    /**
     * Get the most the bank lends.
     * 
     * @param value The price of what is built, in Flakes.
     * @return The amount, in Flakes.
     */
    long getMost(long value)
    {
        return Math.round(rules.least() + rules.share() * value);
    }

    /**
     * Get what the bank asks.
     * 
     * @return The rules.
     */
    public LoanRules getRules()
    {
        return rules;
    }

    /**
     * Borrow more.
     * 
     * @param amount The amount, in Flakes.
     */
    void add(long amount)
    {
        owed += amount;
        daily += amount / (rules.years() * GameDate.YEAR);
    }

    /**
     * Pay back.
     * 
     * @param amount The amount, in Flakes, not more than what is left.
     */
    void remove(long amount)
    {
        owed -= amount;
        if (owed == 0)
        {
            daily = 0;
        }
    }

    /**
     * Write the loan for a saved game.
     * 
     * @param file Where to write.
     */
    void write(StateWriter file)
    {
        file.put(OWED_KEY, owed);
        file.put(DAILY_KEY, daily);
    }

    /**
     * Read the loan again from a saved game.
     * 
     * @param file What was written.
     */
    void read(StateReader file)
    {
        owed = file.getLong(OWED_KEY, 0);
        daily = file.getDouble(DAILY_KEY, 0);
    }
}
