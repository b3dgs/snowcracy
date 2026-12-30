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

import java.util.List;

import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.operation.Operation;
import com.b3dgs.snowcracy.operation.Status;
import com.b3dgs.snowcracy.operation.Works;
import com.b3dgs.snowcracy.resort.CannonLine;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.visitors.Party;

/**
 * The money of the resort. The visitors pay each day, and what is open and what is built costs. What is planned is paid
 * when it is built, and until then its cost is set aside: the plan never costs more than the money there is. The money
 * can go under 0, then nothing more can be planned.
 */
public final class Budget
{
    /** The name of the money in a saved game. */
    private static final String CASH_KEY = "cash";
    /** The name of the accounts of the season in a saved game. */
    private static final String CURRENT_KEY = "current";
    /** The name of the accounts of the season before in a saved game. */
    private static final String LAST_KEY = "last";
    /** The meters of a kilometer. */
    private static final double KILOMETER = 1000;

    /** What things cost. */
    private final Prices prices;
    /** What is built. */
    private final Works works;
    /** The money, in Flakes. */
    private long cash;
    /** What came and went since the last winter. */
    private Ledger current = new Ledger();
    /** What came and went in the season before, <code>null</code> in the first one. */
    private Ledger last;

    /**
     * Create the budget.
     * 
     * @param prices What things cost.
     * @param works What is built.
     * @param development How much of a whole resort is already built at the start, from 0 to 1.
     */
    Budget(Prices prices, Works works, double development)
    {
        super();
        this.prices = prices;
        this.works = works;
        cash = Math.round(prices.budget().getCash(development));
    }

    /**
     * Tell whether a plan can be paid. One that costs no more than the plan before always can, even in debt.
     * 
     * @param plan The plan as it is.
     * @param next The plan as it would be.
     * @return <code>true</code> if it can.
     */
    public boolean isAffordable(Resort plan, Resort next)
    {
        final long cost = getPlanned(next);
        return cost <= cash || cost <= getPlanned(plan);
    }

    /**
     * Get what the works will cost.
     * 
     * @param plan The plan.
     * @return The cost of what is not built yet, in Flakes.
     */
    public long getPlanned(Resort plan)
    {
        return getCost(plan, false);
    }

    /**
     * Pay the works, just before they are done.
     * 
     * @param plan The plan.
     */
    public void build(Resort plan)
    {
        spend(Entry.WORKS, getPlanned(plan));
    }

    /**
     * Take the money of a day that ends.
     * 
     * @param resort The resort.
     * @param operation What was open.
     * @param parties The visitors.
     * @param water The water the snow cannons used, in cubic meters.
     * @param energy The electricity they used, in kilowatt hours.
     */
    public void pass(Resort resort, Operation operation, List<Party> parties, double water, double energy)
    {
        final Running running = prices.budget().running();
        sell(parties, getPass(operation, resort));
        double lifts = 0;
        for (int i = 0; i < resort.lifts().size(); i++)
        {
            if (operation.getLift(i) == Status.OPEN)
            {
                lifts += running.lift() + running.power() * prices.getCost(resort.lifts().get(i));
            }
        }
        spend(Entry.LIFTS, Math.round(lifts));
        spend(Entry.RUNS, Math.round(running.run() * getOpen(operation, resort)));
        spend(Entry.SNOW, Math.round(running.water() * water + running.energy() * energy));
        spend(Entry.UPKEEP, Math.round(running.upkeep() * getCost(resort, true) / GameDate.YEAR));
        spend(Entry.OFFICES, Math.round(running.office()));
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
     * Get the price of the lifts for a day.
     * 
     * @param operation What is open.
     * @param resort The resort.
     * @return The price, in Flakes, 0 with nothing open.
     */
    public int getPass(Operation operation, Resort resort)
    {
        return prices.budget().income().getPass(getOpen(operation, resort));
    }

    /**
     * Write the money for a saved game.
     * 
     * @param file Where to write.
     */
    public void write(StateWriter file)
    {
        file.put(CASH_KEY, cash);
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
     * @throws IllegalArgumentException If it does not fit.
     */
    public void read(StateReader file)
    {
        cash = file.getLong(CASH_KEY, cash);
        current = Ledger.read(file.getPart(CURRENT_KEY));
        last = file.has(LAST_KEY) ? Ledger.read(file.getPart(LAST_KEY)) : null;
    }

    /**
     * Get what things cost.
     * 
     * @return The prices.
     */
    public Prices getPrices()
    {
        return prices;
    }

    /**
     * Get the money.
     * 
     * @return The money, in Flakes, negative in debt.
     */
    public long getCash()
    {
        return cash;
    }

    /**
     * Get what came and went since the end of the last winter.
     * 
     * @return The accounts.
     */
    public Ledger getCurrent()
    {
        return current;
    }

    /**
     * Get what came and went in the season before.
     * 
     * @return The accounts, <code>null</code> in the first season.
     */
    public Ledger getLast()
    {
        return last;
    }

    /**
     * Let the visitors pay a day.
     * 
     * @param parties The visitors.
     * @param pass The price of the lifts, in Flakes.
     */
    private void sell(List<Party> parties, int pass)
    {
        final Income income = prices.budget().income();
        double passes = 0;
        double shops = 0;
        for (final Party party : parties)
        {
            final double paid = income.getPaid(pass, party.getBudget());
            passes += paid * party.getSize();
            shops += income.getShops(party.getBudget() - paid) * party.getSize();
        }
        earn(Entry.PASSES, Math.round(passes));
        earn(Entry.SHOPS, Math.round(shops));
    }

    /**
     * Take money.
     * 
     * @param entry Why.
     * @param amount The amount, in Flakes.
     */
    private void earn(Entry entry, long amount)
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
    private void spend(Entry entry, long amount)
    {
        cash -= amount;
        current.add(entry, amount);
    }

    /**
     * Get what a part of a plan costs.
     * 
     * @param plan The plan.
     * @param built Whether to count what is built, or what is not.
     * @return The cost, in Flakes.
     */
    private long getCost(Resort plan, boolean built)
    {
        long cost = 0;
        for (final Lift lift : plan.lifts())
        {
            cost += works.isBuilt(plan, lift) == built ? prices.getCost(lift) : 0;
        }
        for (final Run run : plan.runs())
        {
            cost += works.isBuilt(run) == built ? prices.getRunCost(run.profile().length()) : 0;
        }
        for (final CannonLine line : plan.cannons())
        {
            cost += works.isBuilt(line) == built ? prices.cannons().getCost(line) : 0;
        }
        return cost;
    }

    /**
     * Get the length of the open runs.
     * 
     * @param operation What is open.
     * @param resort The resort.
     * @return The length, in kilometers.
     */
    private static double getOpen(Operation operation, Resort resort)
    {
        double open = 0;
        for (int i = 0; i < resort.runs().size(); i++)
        {
            if (operation.getRun(i) == Status.OPEN)
            {
                open += resort.runs().get(i).profile().length() / KILOMETER;
            }
        }
        return open;
    }
}
