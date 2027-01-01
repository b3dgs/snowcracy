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

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.economy.Budget;
import com.b3dgs.snowcracy.economy.Prices;
import com.b3dgs.snowcracy.maintenance.Breakdown;
import com.b3dgs.snowcracy.maintenance.Maintenance;
import com.b3dgs.snowcracy.operation.Operation;
import com.b3dgs.snowcracy.operation.Status;
import com.b3dgs.snowcracy.operation.Works;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.ResortEditor;
import com.b3dgs.snowcracy.visitors.Traffic;

/**
 * What the days do to the lifts: their wear, their breakdowns, and the works with their overhauls.
 */
final class LiftCare
{
    /** The resort. */
    private final ResortEditor editor;
    /** What is built. */
    private final Works works;
    /** What is open. */
    private final Operation operation;
    /** The state of the lifts. */
    private final Maintenance maintenance;
    /** The money. */
    private final Budget budget;
    /** What things cost. */
    private final Prices prices;
    /** The breakdowns of the day. */
    private int breakdowns;

    /**
     * Create the care of the lifts.
     * 
     * @param editor The resort.
     * @param works What is built.
     * @param operation What is open, with the state of the lifts.
     * @param budget The money.
     * @param prices What things cost.
     */
    LiftCare(ResortEditor editor, Works works, Operation operation, Budget budget, Prices prices)
    {
        super();
        this.editor = editor;
        this.works = works;
        this.operation = operation;
        maintenance = operation.getMaintenance();
        this.budget = budget;
        this.prices = prices;
    }

    /**
     * Wear the lifts that ran on the day that ends.
     * 
     * @param traffic How many people took them.
     * @param refresh What reads the plan again, for one that changed on this very step.
     */
    void wear(Traffic traffic, Runnable refresh)
    {
        if (!operation.isOf(editor.getResort()))
        {
            refresh.run();
        }
        maintenance.pass(editor.getResort(), this::isOpen, traffic::getUse);
    }

    /**
     * Work for a day on what is planned on the mountain. A lift that is finished is new, and nothing before it can be
     * undone.
     * 
     * @param open Whether new works can start.
     */
    void build(boolean open)
    {
        final Resort resort = editor.getResort();
        final Set<Lift> old = Collections.newSetFromMap(new IdentityHashMap<>());
        resort.lifts().stream().filter(lift -> works.isBuilt(resort, lift)).forEach(old::add);
        if (works.pass(resort, open))
        {
            maintenance.build(resort, old::contains);
            works.clean(resort);
            editor.settle();
        }
    }

    /**
     * Do the overhauls, when the winter starts, and keep the changes of the works season for good.
     */
    void overhaul()
    {
        final Resort resort = editor.getResort();
        budget.repair(getOverhaulCost(resort));
        maintenance.build(resort, lift -> works.isBuilt(resort, lift) && !operation.isOverhauled(resort, lift));
        operation.getOrders().endOverhauls();
        works.clean(resort);
        editor.settle();
    }

    /**
     * Let lifts break down, among those that would run on this day, and pay the repairs.
     * 
     * @param date The day.
     * @return <code>true</code> if a lift broke down, so that what is open changes.
     */
    boolean breakDown(GameDate date)
    {
        final List<Breakdown> broken = maintenance.breakDown(editor.getResort(), date.number(), this::isOpen);
        broken.forEach(breakdown -> budget.repair(prices.getRepairCost(breakdown)));
        breakdowns = broken.size();
        return breakdowns > 0;
    }

    /**
     * Count the breakdowns of the day and the lifts under repair.
     * 
     * @param report The report of the winter.
     */
    void count(WinterReport report)
    {
        final Resort resort = editor.getResort();
        final long stopped = resort.lifts().stream().filter(lift -> maintenance.getRepair(resort, lift) > 0).count();
        report.addRepairs(breakdowns, (int) stopped);
    }

    /**
     * Get what the overhauls planned cost.
     * 
     * @param resort The resort.
     * @return The cost, in Flakes.
     */
    long getOverhaulCost(Resort resort)
    {
        long cost = 0;
        for (final Lift lift : resort.lifts())
        {
            cost += operation.isOverhauled(resort, lift) ? prices.getOverhaulCost(lift) : 0;
        }
        return cost;
    }

    /**
     * Check if a lift runs on this day.
     * 
     * @param index The number of the lift.
     * @return <code>true</code> if it is open.
     */
    private boolean isOpen(int index)
    {
        return operation.getLift(index) == Status.OPEN;
    }
}
