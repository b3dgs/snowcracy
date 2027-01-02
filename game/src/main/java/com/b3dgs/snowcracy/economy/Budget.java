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
import java.util.function.Supplier;
import java.util.function.ToLongFunction;

import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.operation.Automation;
import com.b3dgs.snowcracy.operation.Operation;
import com.b3dgs.snowcracy.operation.Status;
import com.b3dgs.snowcracy.operation.Works;
import com.b3dgs.snowcracy.resort.CannonLine;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.NordicTrail;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.school.Lessons;
import com.b3dgs.snowcracy.visitors.Party;

/**
 * The money of a resort, shared with the other resorts of the player. The visitors pay each day, and what is open and
 * what is built costs. What is planned is paid when it is built, and until then its cost is set aside: the plans never
 * cost more than the money there is. The money can go under 0, then nothing more can be planned.
 */
public final class Budget
{
    /** The name of the price the player chose in a saved game. */
    private static final String FARE_KEY = "fare";
    /** The name of the price the visitors of the day pay in a saved game. */
    private static final String POSTED_KEY = "posted";
    /** Saved merger. */
    private static final String MERGED_KEY = "merged";
    /** The meters of a kilometer. */
    private static final double KILOMETER = 1000;

    /** What things cost. */
    private final Prices prices;
    /** What is built. */
    private final Works works;
    /** The money of all the resorts of the player. */
    private final Treasury treasury;
    /** What the resort is worth against the usual one, from 0 to 1. */
    private final double worth;
    /** The resort as the player plans it. */
    private Supplier<Resort> plan;
    /** The town. */
    private TownAccount town = TownAccount.NONE;
    /** The cable car to the first resort. */
    private LinkAccount link = LinkAccount.NONE;
    /** The runs open in the resorts linked to this one, in kilometers. */
    private double beside;
    /** What the overhauls planned in a resort cost. */
    private ToLongFunction<Resort> overhauls = resort -> 0;
    /** The price of the lifts the player chose, in Flakes. */
    private int fare;
    /** The price the visitors of the day pay when the player chooses it, in Flakes. */
    private int posted;
    /** Whether the resort was merged: its owners then keep a share of what it earns. */
    private boolean merged;
    /** What the price of the electricity is multiplied by. */
    private double energyPrice = 1;

    /**
     * Create the budget.
     * 
     * @param prices What things cost.
     * @param works What is built.
     * @param treasury The money.
     * @param worth What the resort is worth against the usual one, from 0 to 1.
     */
    private Budget(Prices prices, Works works, Treasury treasury, double worth)
    {
        super();
        this.prices = prices;
        this.works = works;
        this.treasury = treasury;
        this.worth = worth;
    }

    /**
     * Create the budget of the first resort of the player.
     * 
     * @param prices What things cost.
     * @param works What is built.
     * @param development How much of a whole resort is already built at the start, from 0 to 1.
     */
    Budget(Prices prices, Works works, double development)
    {
        this(prices, works, new Treasury(prices.budget(), development), 1);
    }

    /**
     * Create the budget of another resort, which shares the money of this one once it {@link #join joins}.
     * 
     * @param others What is built in the other resort.
     * @param value What the other resort is worth against the usual one, from 0 to 1 ({@link WorthRules}).
     * @return The budget.
     */
    public Budget create(Works others, double value)
    {
        return new Budget(prices, others, treasury, value);
    }

    /**
     * Set the resort.
     * 
     * @param planned Gives the resort as the player plans it.
     */
    public void setPlan(Supplier<Resort> planned)
    {
        plan = planned;
    }

    /**
     * Get the price of the resort for another one: a share of what its lifts, its runs, its snow cannons and its town
     * cost, less where the sun and the slopes bring less. A mountain without lifts only costs the right to build there.
     * 
     * @return The price, in Flakes, rounded to thousands.
     */
    public long getPrice()
    {
        final BudgetRules rules = prices.budget();
        final double price = plan.get().lifts().isEmpty()
                        ? rules.concession()
                        : rules.resort() * worth * (getBuilt() + town.getValue());
        return Math.round(price / KILOMETER) * (long) KILOMETER;
    }

    /**
     * Get what the resort asks to merge with another one.
     * 
     * @return The reputation it asks, and what its owners keep of what it earns.
     */
    public MergerRules getMerger()
    {
        return prices.budget().merger().scale(worth);
    }

    /**
     * Pay another resort.
     * 
     * @param other Its budget.
     * @return <code>true</code> if it was paid, <code>false</code> if the money left by the plans is not enough.
     */
    public boolean buy(Budget other)
    {
        final long price = other.getPrice();
        final boolean payable = isPayable(plan.get(), price);
        if (payable)
        {
            spend(Entry.RESORTS, price);
        }
        return payable;
    }

    /**
     * Take the resort in another way than with money: its owners keep a share of what it earns.
     */
    public void merge()
    {
        merged = true;
    }

    /**
     * Share the money with another resort.
     * 
     * @param other Its budget, created by this one.
     */
    public void join(Budget other)
    {
        treasury.add(other);
    }

    /**
     * Tell whether the game is lost: the resorts of the player are bankrupt.
     * 
     * @return <code>true</code> if it is.
     */
    public boolean isLost()
    {
        return treasury.getSolvency().isBankrupt();
    }

    /**
     * Get the money of all the resorts of the player.
     * 
     * @return The money.
     */
    public Treasury getTreasury()
    {
        return treasury;
    }

    /**
     * Get what the lifts, the runs and the snow cannons that are built cost.
     * 
     * @return The cost, in Flakes.
     */
    long getBuilt()
    {
        return getCost(plan.get(), true) + link.getValue();
    }

    /**
     * Get what is planned in the resort costs.
     * 
     * @return The cost, in Flakes.
     */
    long getPlanned()
    {
        return getOwn(plan.get());
    }

    /**
     * Set the town. Without it, there is none.
     * 
     * @param account The town.
     */
    public void setTown(TownAccount account)
    {
        town = account;
    }

    /**
     * Set the cable car to the first resort. Without it, there is none.
     * 
     * @param account The cable car.
     */
    public void setLink(LinkAccount account)
    {
        link = account;
    }

    /**
     * Set the runs that a pass of the resort also opens, in those linked to it.
     * 
     * @param kilometers Their length, in kilometers.
     */
    public void setBeside(double kilometers)
    {
        beside = kilometers;
    }

    /**
     * Get the length of the runs open in the resort.
     * 
     * @param operation What is open.
     * @return The length, in kilometers.
     */
    public double getOpen(Operation operation)
    {
        return getOpen(operation, plan.get());
    }

    /**
     * Set what the overhauls planned cost: they are set aside and paid with the works.
     * 
     * @param planned The cost of those of a resort, in Flakes.
     */
    public void setOverhauls(ToLongFunction<Resort> planned)
    {
        overhauls = planned;
    }

    /**
     * Pay the people hired for the winter.
     * 
     * @param wages Their wages of the day, in Flakes.
     */
    public void hire(long wages)
    {
        spend(Entry.STAFF, wages);
    }

    /**
     * Pay the shuttles from the car parks to the lifts.
     * 
     * @param cost Their cost of the day, in Flakes.
     */
    public void drive(long cost)
    {
        spend(Entry.SHUTTLES, cost);
    }

    /**
     * Pay what is finished or bought, and the shapers who keep the snowpark as it is.
     * 
     * @param works What was built for the first time or bought, in Flakes, under 0 for what was sold.
     * @param care What the snowpark costs each day, in Flakes.
     */
    public void shape(long works, long care)
    {
        spend(Entry.WORKS, works);
        spend(Entry.RUNS, care);
    }

    /**
     * Count the day of the cross-country ski trails.
     * 
     * @param passes What the skiers pay to use them, in Flakes.
     * @param shops What they leave in the shops, in Flakes.
     * @param care What the grooming costs, in Flakes.
     */
    public void glide(long passes, long shops, long care)
    {
        if (merged)
        {
            spend(Entry.PARTNERS, Math.round(getMerger().share() * (passes + shops)));
        }
        earn(Entry.TRAILS, passes);
        earn(Entry.SHOPS, shops);
        spend(Entry.RUNS, care);
    }

    /**
     * Pay the repair of a lift.
     * 
     * @param cost The cost, in Flakes.
     */
    public void repair(long cost)
    {
        spend(Entry.REPAIRS, cost);
    }

    /**
     * Receive or pay what an event brings or costs.
     * 
     * @param amount The money, in Flakes, negative when it is paid.
     */
    public void happen(long amount)
    {
        if (amount > 0)
        {
            earn(Entry.GAINS, amount);
        }
        else if (amount < 0)
        {
            spend(Entry.EVENTS, -amount);
        }
    }

    /**
     * Change the price of the electricity.
     * 
     * @param factor What it is multiplied by, 1 for the usual one.
     */
    public void setEnergy(double factor)
    {
        energyPrice = factor;
    }

    /**
     * Tell whether something more can be planned.
     * 
     * @param plan The plan as it is.
     * @param cost What it would cost more, in Flakes.
     * @return <code>true</code> if it can be paid too.
     */
    public boolean isPayable(Resort plan, long cost)
    {
        return getPlanned(plan) + cost <= getCash();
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
        return cost <= getCash() || cost <= getPlanned(plan);
    }

    /**
     * Get what the works will cost, on the mountain and in the town.
     * 
     * @param plan The plan of the mountain.
     * @return The cost of what is not built yet, in Flakes.
     */
    public long getPlanned(Resort plan)
    {
        return getOwn(plan) + treasury.getPlanned(this);
    }

    /**
     * Get what a plan of this resort alone costs.
     * 
     * @param plan The plan.
     * @return The cost, in Flakes.
     */
    private long getOwn(Resort plan)
    {
        return getWorks(plan) + overhauls.applyAsLong(plan);
    }

    /**
     * Get what the works that are not finished cost.
     * 
     * @param plan The plan.
     * @return The cost, in Flakes, without the overhauls.
     */
    public long getWorks(Resort plan)
    {
        return getCost(plan, false) + town.getPlanned() + link.getPlanned();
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
                lifts += energyPrice * running.power() * prices.getCost(resort.lifts().get(i));
            }
        }
        if (link.isRunning())
        {
            lifts += running.lift() + energyPrice * running.power() * link.getValue();
        }
        spend(Entry.LIFTS, Math.round(lifts));
        spend(Entry.RUNS, Math.round(running.run() * operation.getCare().getGroomed()));
        spend(Entry.SNOW, Math.round(running.water() * water + energyPrice * running.energy() * energy));
        final long built = getCost(resort, true) + town.getValue() + link.getValue();
        spend(Entry.UPKEEP, Math.round(running.upkeep() * built / GameDate.YEAR));
        spend(Entry.OFFICES, Math.round(running.office()));
        posted = fare;
    }

    /**
     * Get what is owed to the bank.
     * 
     * @return The loan.
     */
    public Loan getLoan()
    {
        return treasury.getLoan();
    }

    /**
     * Let the player choose the price of the lifts, from the one of the game.
     * 
     * @param operation What is open.
     * @param resort The resort.
     */
    public void startFare(Operation operation, Resort resort)
    {
        final double open = getOpen(operation, resort);
        double length = 0;
        for (final Run run : resort.runs())
        {
            length += run.profile().length() / KILOMETER;
        }
        fare = prices.budget().fare().change(prices.budget().income().getPass(open > 0 ? open : length), 0);
        posted = fare;
    }

    /**
     * Change the price of the lifts the player chose, for the visitors of the next day.
     * 
     * @param steps The steps, negative to lower it.
     */
    public void changeFare(int steps)
    {
        fare = prices.budget().fare().change(fare, steps);
    }

    /**
     * Get the price of the lifts the player chose, which the visitors of the next day pay.
     * 
     * @return The price, in Flakes.
     */
    public int getFare()
    {
        return fare;
    }

    /**
     * Get the price of the lifts for a day: the one of the game, or the one of the player.
     * 
     * @param operation What is open.
     * @param resort The resort.
     * @return The price, in Flakes, 0 with nothing open.
     */
    public int getPass(Operation operation, Resort resort)
    {
        final int usual = getUsualPass(operation, resort);
        return usual == 0 || operation.getOrders().isAutomatic(Automation.PRICE) ? usual : posted;
    }

    /**
     * Get the price of the lifts that suits what is open.
     * 
     * @param operation What is open.
     * @param resort The resort.
     * @return The price, in Flakes, 0 with nothing open.
     */
    public int getUsualPass(Operation operation, Resort resort)
    {
        final double open = getOpen(operation, resort);
        return prices.budget().income().getPass(open > 0 ? open + beside : 0);
    }

    /**
     * Compare the price of the lifts with the one that suits what is open.
     * 
     * @param operation What is open.
     * @param resort The resort.
     * @return 1 for the same price or with nothing open, 2 for the double.
     */
    public double getDearness(Operation operation, Resort resort)
    {
        return getPass(operation, resort) / (double) Math.max(1, getUsualPass(operation, resort));
    }

    /**
     * Write the money for a saved game.
     * 
     * @param file Where to write.
     */
    public void write(StateWriter file)
    {
        if (treasury.isFirst(this))
        {
            treasury.write(file);
        }
        file.put(FARE_KEY, fare);
        file.put(POSTED_KEY, posted);
        file.put(MERGED_KEY, merged);
    }

    /**
     * Read the money again from a saved game.
     * 
     * @param file What was written.
     * @throws IllegalArgumentException If it does not fit.
     */
    public void read(StateReader file)
    {
        if (treasury.isFirst(this))
        {
            treasury.read(file);
        }
        fare = file.getInt(FARE_KEY, 0);
        posted = file.getInt(POSTED_KEY, fare);
        merged = file.getBoolean(MERGED_KEY, false);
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
        return treasury.getCash();
    }

    /**
     * Get what came and went since the end of the last winter.
     * 
     * @return The accounts.
     */
    public Ledger getCurrent()
    {
        return treasury.getCurrent();
    }

    /**
     * Get what came and went in the season before.
     * 
     * @return The accounts, <code>null</code> in the first season.
     */
    public Ledger getLast()
    {
        return treasury.getLast();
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
        final RentalRules rental = prices.budget().rental();
        double passes = 0;
        double shops = 0;
        double rented = 0;
        double learnt = 0;
        double nights = 0;
        for (final Party party : parties)
        {
            final double paid = income.getPaid(pass, party.getBudget());
            passes += paid * party.getSize();
            final double left = party.getBudget() - paid;
            final int boarders = party.getBoarders();
            final double gear = party.isRenting() && party.isEquipped()
                            ? rental.getPaid(party.getSize() - boarders, boarders, left)
                            : 0;
            rented += gear * rental.share();
            final double lessons = getLessons(party, left - gear / party.getSize());
            learnt += lessons * prices.budget().lesson().share();
            shops += income.getShops(left * party.getSize() - gear - lessons, town.getServices());
            nights += party.getDays() > 1 ? party.getSize() : 0;
        }
        if (merged)
        {
            final double rents = nights * town.getRent();
            final double takings = passes + shops + rented + learnt + rents;
            spend(Entry.PARTNERS, Math.round(getMerger().share() * takings));
        }
        earn(Entry.PASSES, Math.round(passes));
        earn(Entry.SHOPS, Math.round(shops));
        earn(Entry.RENTALS, Math.round(rented));
        earn(Entry.LESSONS, Math.round(learnt));
        earn(Entry.RENTS, Math.round(nights * town.getRent()));
    }

    /**
     * Get what a party pays for the lessons of the day.
     * 
     * @param party The party.
     * @param left What is left of the budget of each one, in Flakes.
     * @return The price for all of them, in Flakes.
     */
    private double getLessons(Party party, double left)
    {
        final Lessons lessons = party.getLessons();
        return lessons.isTaught() ? prices.budget().lesson().getPaid(lessons.getChildren(), lessons.getAdults(), left)
                                  : 0;
    }

    /**
     * Take money.
     * 
     * @param entry Why.
     * @param amount The amount, in Flakes.
     */
    private void earn(Entry entry, long amount)
    {
        treasury.earn(entry, amount);
    }

    /**
     * Pay money.
     * 
     * @param entry Why.
     * @param amount The amount, in Flakes.
     */
    public void spend(Entry entry, long amount)
    {
        treasury.spend(entry, amount);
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
            cost += works.isBuilt(run) == built ? prices.getRunCost(run.grade(), run.profile().length()) : 0;
        }
        for (final CannonLine line : plan.cannons())
        {
            cost += works.isBuilt(line) == built ? prices.cannons().getCost(line) : 0;
        }
        for (final NordicTrail trail : plan.trails())
        {
            cost += works.isBuilt(trail) == built ? prices.getTrailCost(trail.length()) : 0;
        }
        return cost
               + plan.blasts()
                     .stream()
                     .filter(line -> works.isBuilt(line) == built)
                     .mapToLong(line -> prices.getBlastCost(line.length()))
                     .sum();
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
