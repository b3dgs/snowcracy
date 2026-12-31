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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.calendar.Period;

/**
 * Test {@link Solvency}.
 */
final class SolvencyTest
{
    /** The winter, from the first of December to the 25th of April. */
    private static final Period WINTER = new Period(334, 114);
    /** The first day of the second winter. */
    private static final int DECEMBER = GameDate.YEAR + 334;
    /** The days the bank waits. */
    private static final int PATIENCE = 120;

    /**
     * Create the test.
     */
    SolvencyTest()
    {
        super();
    }

    /**
     * Follow some days with the same money.
     * 
     * @param bank The bank.
     * @param from The first day.
     * @param days The days.
     * @param cash The money.
     * @return The times the player is told.
     */
    private static int follow(Solvency bank, int from, int days, long cash)
    {
        int told = 0;
        for (int i = 0; i < days; i++)
        {
            told += bank.follow(new GameDate(from + i), cash, WINTER) ? 1 : 0;
        }
        return told;
    }

    /**
     * Test that a debt at the start of a winter has this winter, and one in its middle the next one.
     */
    @Test
    void testDeadline()
    {
        final Solvency early = new Solvency(PATIENCE);
        assertNull(early.getLastDay());
        assertFalse(early.follow(new GameDate(DECEMBER), 0, WINTER));
        assertTrue(early.follow(new GameDate(DECEMBER), -1, WINTER));
        assertEquals(new GameDate(2 * GameDate.YEAR + WINTER.last()), early.getLastDay());

        final Solvency late = new Solvency(PATIENCE);
        assertTrue(late.follow(new GameDate(DECEMBER + 60), -1, WINTER));
        assertEquals(new GameDate(3 * GameDate.YEAR + WINTER.last()), late.getLastDay());

        final Solvency hard = new Solvency(0);
        assertTrue(hard.follow(new GameDate(DECEMBER + 60), -1, WINTER));
        assertEquals(new GameDate(2 * GameDate.YEAR + WINTER.last()), hard.getLastDay());
    }

    /**
     * Test that the player is warned, warned again, then bankrupt for good.
     */
    @Test
    void testBankrupt()
    {
        final Solvency bank = new Solvency(PATIENCE);
        bank.follow(new GameDate(DECEMBER), -1, WINTER);
        final int last = bank.getLastDay().number();
        assertEquals(1, follow(bank, DECEMBER + 1, last - DECEMBER, -1));
        assertFalse(bank.isBankrupt());
        assertTrue(bank.follow(new GameDate(last + 1), -1, WINTER));
        assertTrue(bank.isBankrupt());
        assertEquals(0, follow(bank, last + 2, 10, 1_000));
        assertTrue(bank.isBankrupt());
    }

    /**
     * Test that the bank forgets the debt of a resort that stays out of it, and not of one that falls again at once.
     */
    @Test
    void testRecover()
    {
        final Solvency bank = new Solvency(PATIENCE);
        bank.follow(new GameDate(DECEMBER), -1, WINTER);
        final GameDate last = bank.getLastDay();
        assertEquals(0, follow(bank, DECEMBER + 1, Solvency.SAFE - 1, 5));
        assertFalse(bank.follow(new GameDate(DECEMBER + Solvency.SAFE), -1, WINTER));
        assertEquals(last, bank.getLastDay());
        assertEquals(0, follow(bank, DECEMBER + Solvency.SAFE + 1, Solvency.SAFE, 5));
        assertNull(bank.getLastDay());

        // Out of debt on the last day is enough.
        bank.follow(new GameDate(DECEMBER + 80), -1, WINTER);
        final int end = bank.getLastDay().number() + 1;
        assertFalse(bank.follow(new GameDate(end), 0, WINTER));
        assertNull(bank.getLastDay());
        assertTrue(bank.follow(new GameDate(end + 1), -1, WINTER));
        assertFalse(bank.isBankrupt());
    }
}
