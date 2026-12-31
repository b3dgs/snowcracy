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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * The money the resorts of the player share: the cash, the loans and the accounts of the season.
 */
public final class Treasury
{
    /** The name of the money in a saved game. */
    private static final String CASH_KEY = "cash";
    /** The name of the accounts of the season in a saved game. */
    private static final String CURRENT_KEY = "current";
    /** The name of the accounts of the season before in a saved game. */
    private static final String LAST_KEY = "last";
    /** The name of the loan in a saved game. */
    private static final String LOAN_KEY = "loan";
    /** The name of what the bank waits for in a saved game. */
    private static final String SOLVENCY_KEY = "solvency";

    /** The budgets of the resorts, the first one of the game first. */
    private final List<Budget> budgets = new ArrayList<>();
    /** What is owed to the bank. */
    private final Loan loan;
    /** Whether the resorts can go on. */
    private final Solvency solvency;
    /** The money, in Flakes. */
    private long cash;
    /** What came and went since the last winter. */
    private Ledger current = new Ledger();
    /** What came and went in the season before, <code>null</code> in the first one. */
    private Ledger last;

    /**
     * Create the money.
     * 
     * @param rules What the money follows.
     * @param development How much of a whole resort is already built at the start, from 0 to 1.
     */
    Treasury(BudgetRules rules, double development)
    {
        super();
        loan = new Loan(rules.loan());
        solvency = new Solvency(rules.loan().patience());
        cash = Math.round(rules.getCash(development));
    }

    /**
     * Add a resort of the player.
     * 
     * @param budget Its budget.
     */
    void add(Budget budget)
    {
        budgets.add(budget);
    }

    /**
     * Tell whether a budget is the one of the first resort.
     * 
     * @param budget The budget.
     * @return <code>true</code> if it is.
     */
    boolean isFirst(Budget budget)
    {
        return budgets.get(0) == budget;
    }

    /**
     * Get what is planned in the other resorts.
     * 
     * @param except The budget of the resort left out.
     * @return The cost, in Flakes.
     */
    long getPlanned(Budget except)
    {
        long planned = 0;
        for (final Budget budget : budgets)
        {
            planned += budget == except ? 0 : budget.getPlanned();
        }
        return planned;
    }

    /**
     * Get what all that is built cost, without the towns.
     * 
     * @return The cost, in Flakes.
     */
    private long getBuilt()
    {
        long built = 0;
        for (final Budget budget : budgets)
        {
            built += budget.getBuilt();
        }
        return built;
    }

    /**
     * Pay the bank for a day.
     */
    public void pass()
    {
        final long part = loan.getPart();
        spend(Entry.INTEREST, loan.getInterest());
        spend(Entry.REPAID, part);
        loan.remove(part);
    }

    /**
     * Get the most the bank lends now.
     * 
     * @return The amount, with what is already owed, in Flakes.
     */
    public long getCredit()
    {
        return loan.getMost(getBuilt());
    }

    /**
     * Tell whether the bank lends more.
     * 
     * @return <code>true</code> if it does.
     */
    public boolean canBorrow()
    {
        return !solvency.isBankrupt() && loan.getOwed() + loan.getStep() <= getCredit();
    }

    /**
     * Borrow a step, if the bank lends it.
     */
    public void borrow()
    {
        if (canBorrow())
        {
            loan.add(loan.getStep());
            earn(Entry.BORROWED, loan.getStep());
        }
    }

    /**
     * Tell whether a step of the loan can be paid back.
     * 
     * @return <code>true</code> if there is a loan, and the money for it.
     */
    public boolean canRepay()
    {
        return loan.getOwed() > 0 && cash >= loan.getReturn();
    }

    /**
     * Pay back a step of the loan, or what is left of it, if there is the money.
     */
    public void repay()
    {
        if (canRepay())
        {
            final long amount = loan.getReturn();
            spend(Entry.REPAID, amount);
            loan.remove(amount);
        }
    }

    /**
     * Get the loan.
     * 
     * @return What is owed to the bank.
     */
    Loan getLoan()
    {
        return loan;
    }

    /**
     * Get whether the resorts can go on.
     * 
     * @return What the bank waits for.
     */
    public Solvency getSolvency()
    {
        return solvency;
    }

    /**
     * Get the money.
     * 
     * @return The money, in Flakes.
     */
    public long getCash()
    {
        return cash;
    }

    /**
     * Get the accounts of the season.
     * 
     * @return What came and went since the last winter.
     */
    Ledger getCurrent()
    {
        return current;
    }

    /**
     * Get the accounts of the season before.
     * 
     * @return What came and went, <code>null</code> in the first season.
     */
    Ledger getLast()
    {
        return last;
    }

    /**
     * Close the accounts, at the end of a winter.
     */
    public void close()
    {
        last = current;
        current = new Ledger();
    }

    /**
     * Take money.
     * 
     * @param entry Why.
     * @param amount The amount, in Flakes.
     */
    void earn(Entry entry, long amount)
    {
        cash += amount;
        current.add(entry, amount);
    }

    /**
     * Pay money.
     * 
     * @param entry Why.
     * @param amount The amount, in Flakes.
     */
    void spend(Entry entry, long amount)
    {
        cash -= amount;
        current.add(entry, amount);
    }

    /**
     * Write the money for a saved game.
     * 
     * @param file Where to write.
     */
    void write(StateWriter file)
    {
        file.put(CASH_KEY, cash);
        file.putPart(LOAN_KEY, loan::write);
        file.putPart(SOLVENCY_KEY, solvency::write);
        file.putPart(CURRENT_KEY, current::write);
        if (last != null)
        {
            file.putPart(LAST_KEY, last::write);
        }
    }

    /**
     * Read the money again from a saved game.
     * 
     * @param file What was written.
     */
    void read(StateReader file)
    {
        cash = file.getLong(CASH_KEY, cash);
        loan.read(file.getPart(LOAN_KEY));
        solvency.read(file.getPart(SOLVENCY_KEY));
        current = Ledger.read(file.getPart(CURRENT_KEY));
        last = file.has(LAST_KEY) ? Ledger.read(file.getPart(LAST_KEY)) : null;
    }
}
