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
package com.b3dgs.snowcracy.staff;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.Predicate;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * The people a resort hires for the winter. They sign when it starts, and are paid until its end, whatever is open. A
 * higher pay brings more of them, in winter too, but nobody accepts a lower one before the next winter.
 */
public final class Staff
{
    /** The name of the pay the player offers in a saved game. */
    private static final String ASKED_KEY = "asked";
    /** The name of the pay they signed for. */
    private static final String SIGNED_KEY = "signed";
    /** The meters in a kilometer. */
    private static final double KILOMETER = 1000;

    /** The rules. */
    private final StaffRules rules;
    /** The part of the people wanted who come at the usual pay. */
    private final DoubleSupplier workers;
    /** Whether the game chooses the pay. */
    private final BooleanSupplier automatic;
    /** The people wanted. */
    private final Map<Trade, Integer> needed = new EnumMap<>(Trade.class);
    /** The pay the player offers, in percent. */
    private int asked = StaffRules.USUAL;
    /** The pay they signed for, in percent, 0 out of the winter. */
    private int signed;

    /**
     * Create the staff, with nobody.
     * 
     * @param rules The rules.
     * @param workers Gives the part of the people wanted who come at the usual pay.
     * @param automatic Tells whether the game chooses the pay.
     */
    public Staff(StaffRules rules, DoubleSupplier workers, BooleanSupplier automatic)
    {
        super();
        this.rules = rules;
        this.workers = workers;
        this.automatic = automatic;
        for (final Trade trade : Trade.values())
        {
            needed.put(trade, Integer.valueOf(0));
        }
    }

    /**
     * Count the people a resort needs.
     * 
     * @param resort The resort.
     * @param lifts Tells which lifts need people.
     * @param runs Tells which runs are to groom.
     */
    public void count(Resort resort, Predicate<Lift> lifts, Predicate<Run> runs)
    {
        final int crew = resort.lifts().stream().filter(lifts).mapToInt(lift -> rules.getCrew(lift.type())).sum();
        final double length = resort.runs().stream().filter(runs).mapToDouble(run -> run.profile().length()).sum();
        needed.put(Trade.CREW, Integer.valueOf(crew));
        needed.put(Trade.DRIVERS, Integer.valueOf((int) Math.ceil(length / KILOMETER / rules.reach())));
    }

    /**
     * Start the winter: those who come sign.
     */
    public void start()
    {
        signed = getOffer();
    }

    /**
     * End a day of winter: a higher pay is for the next one.
     */
    public void pass()
    {
        signed = getNext();
    }

    /**
     * End the winter: everybody leaves.
     */
    public void end()
    {
        signed = 0;
    }

    /**
     * Let the player choose the pay, from the one of the game.
     */
    public void startPay()
    {
        asked = signed == 0 ? rules.getAutomaticPay(workers.getAsDouble()) : signed;
    }

    /**
     * Change the pay the player offers.
     * 
     * @param steps The steps, negative for a lower pay.
     */
    public void changePay(int steps)
    {
        asked = Maths.clamp(asked + steps * rules.step(), Math.max(signed, rules.lowest()), rules.highest());
    }

    /**
     * Tell whether the player can offer less: not less than what is signed.
     * 
     * @return <code>true</code> if so.
     */
    public boolean canLower()
    {
        return asked > Math.max(signed, rules.lowest());
    }

    /**
     * Tell whether the player can offer more.
     * 
     * @return <code>true</code> if so.
     */
    public boolean canRaise()
    {
        return asked < rules.highest();
    }

    /**
     * Get the pay.
     * 
     * @return The one they signed for, or the one offered for the coming winter, in percent of the usual one.
     */
    public int getPay()
    {
        return signed == 0 ? getOffer() : signed;
    }

    /**
     * Get the pay from the next day, or for the coming winter.
     * 
     * @return The pay, in percent of the usual one.
     */
    public int getNext()
    {
        return Math.max(signed, getOffer());
    }

    /**
     * Get the people wanted.
     * 
     * @param trade What they do.
     * @return The count.
     */
    public int getNeeded(Trade trade)
    {
        return needed.get(trade).intValue();
    }

    /**
     * Get the people at work, or those who will come for the coming winter.
     * 
     * @param trade What they do.
     * @return The count.
     */
    public int getHired(Trade trade)
    {
        return getHired(trade, getPay());
    }

    /**
     * Get the people at work with the pay of the next day.
     * 
     * @param trade What they do.
     * @return The count.
     */
    public int getExpected(Trade trade)
    {
        return getHired(trade, getNext());
    }

    /**
     * Get the people who are missing.
     * 
     * @param trade What they would do.
     * @return The count.
     */
    public int getMissing(Trade trade)
    {
        return getNeeded(trade) - getHired(trade);
    }

    /**
     * Tell whether there are few workers this winter, or for the coming one.
     * 
     * @return <code>true</code> if the usual pay does not bring all the people wanted.
     */
    public boolean isScarce()
    {
        return workers.getAsDouble() < 1;
    }

    /**
     * Get the people at work.
     * 
     * @return The team.
     */
    public Team getTeam()
    {
        return new Team(rules, getHired(Trade.CREW), getHired(Trade.DRIVERS));
    }

    /**
     * Get what the opinion of the visitors is multiplied by: those who do the work of others are tired and hurried.
     * 
     * @return The factor, 1 when nobody is missing.
     */
    public double getMood()
    {
        final int all = getNeeded(Trade.CREW) + getNeeded(Trade.DRIVERS);
        final int missing = getMissing(Trade.CREW) + getMissing(Trade.DRIVERS);
        return 1 - rules.strain() * missing / Math.max(1, all);
    }

    /**
     * Get what the people at work are paid.
     * 
     * @return The wages of a day of winter, in Flakes.
     */
    public long getWages()
    {
        return getWages(getPay());
    }

    /**
     * Get what the people at work are paid with the pay of the next day.
     * 
     * @return The wages of a day of winter, in Flakes.
     */
    public long getNextWages()
    {
        return getWages(getNext());
    }

    /**
     * Write the staff.
     * 
     * @param file What is written.
     */
    public void write(StateWriter file)
    {
        file.put(ASKED_KEY, asked);
        file.put(SIGNED_KEY, signed);
    }

    /**
     * Read the staff. In a game saved before there was any, nobody signed yet and the pay of the game holds.
     * 
     * @param file What was written.
     */
    public void read(StateReader file)
    {
        asked = Maths.clamp(file.getInt(ASKED_KEY, StaffRules.USUAL), rules.lowest(), rules.highest());
        signed = Maths.clamp(file.getInt(SIGNED_KEY, 0), 0, rules.highest());
    }

    /**
     * Get the pay offered.
     * 
     * @return The pay, in percent.
     */
    private int getOffer()
    {
        return automatic.getAsBoolean() ? rules.getAutomaticPay(workers.getAsDouble()) : asked;
    }

    /**
     * Get the people who come for a pay.
     * 
     * @param trade What they do.
     * @param pay The pay, in percent.
     * @return The count.
     */
    private int getHired(Trade trade, int pay)
    {
        return rules.getHired(trade, getNeeded(trade), workers.getAsDouble(), pay);
    }

    /**
     * Get the wages for a pay.
     * 
     * @param pay The pay, in percent.
     * @return The wages of a day, in Flakes.
     */
    private long getWages(int pay)
    {
        double wages = 0;
        for (final Trade trade : Trade.values())
        {
            wages += getHired(trade, pay) * rules.get(trade).wage();
        }
        return Math.round(wages * pay / StaffRules.USUAL);
    }
}
