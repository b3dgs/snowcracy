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

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.maintenance.Breakdown;
import com.b3dgs.snowcracy.operation.Works;
import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.LiftType;

/**
 * All that has a price in the resort.
 * 
 * @param lifts The prices of the lifts.
 * @param cannons The prices of the snow cannons.
 * @param budget The price of the runs, and what the money follows.
 */
public record Prices(LiftCosts lifts, CannonCosts cannons, BudgetRules budget)
{
    /** The run a path between two resorts costs as much as, in meters. */
    private static final double PATH = 500;
    /** The file of the budget. */
    private static final ResourceKey FILE = new ResourceKey("economy/budget.json");
    /** What a cost is rounded to, in Flakes. */
    private static final double ROUND = 1000;

    /**
     * Load the prices of the game.
     * 
     * @param resources The game resources.
     * @return The prices.
     * @throws com.b3dgs.lionengine.DefinitionException If a file is invalid.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     */
    public static Prices load(Resources resources)
    {
        return new Prices(LiftCosts.load(resources),
                          CannonCosts.load(resources),
                          BudgetRules.read(resources.readJson(FILE, new JsonReader())));
    }

    /**
     * Get the prices of a difficulty.
     * 
     * @param difficulty How heavily each thing weighs.
     * @return The prices.
     */
    public Prices weigh(Difficulty difficulty)
    {
        return new Prices(lifts.weigh(difficulty), cannons.weigh(difficulty), budget.weigh(difficulty));
    }

    /**
     * Create the money of a resort.
     * 
     * @param works What is built.
     * @param development How much of a whole resort is already built at the start, from 0 to 1.
     * @return The budget.
     */
    public Budget create(Works works, double development)
    {
        final Budget budget = new Budget(this, works, development);
        budget.join(budget);
        return budget;
    }

    /**
     * Get what it costs to build a lift.
     * 
     * @param lift The lift.
     * @return The cost, in Flakes, rounded to the thousand.
     */
    public long getCost(Lift lift)
    {
        return lift.middle() == null ? lifts.getCost(lift.type(), lift.length())
                                     : lifts.getBentCost(lift.type(), lift.length());
    }

    /**
     * Get what it costs to link two resorts.
     * 
     * @param type The type of the cable car.
     * @param length Its length, in meters.
     * @return The cost, in Flakes.
     */
    public long getCableCost(LiftType type, double length)
    {
        return lifts.getCost(type, length);
    }

    /**
     * Get what it costs to link two resorts over the ridge between them.
     * 
     * @param type The type of the cable car.
     * @param length Its length, in meters.
     * @return The cost, in Flakes, with the mast on the ridge.
     */
    public long getRidgeCost(LiftType type, double length)
    {
        return lifts.getBentCost(type, length);
    }

    /**
     * Get what it costs to prepare a path between the lifts of two resorts, with its signs and its nets.
     * 
     * @return The cost, in Flakes.
     */
    public long getPathCost()
    {
        return getRunCost(Grade.GREEN, PATH);
    }

    /**
     * Get what it costs to build a run.
     * 
     * @param grade Its grade: a ski route only needs signs.
     * @param length Its length, in meters.
     * @return The cost, in Flakes, rounded to the thousand.
     */
    public long getRunCost(Grade grade, double length)
    {
        return Math.round((grade.isRoute() ? budget.routeMeter() : budget.runMeter()) * length / ROUND) * (long) ROUND;
    }

    /**
     * Get what a cross-country ski trail costs.
     * 
     * @param length Its length, in meters.
     * @return The price, in Flakes.
     */
    public long getTrailCost(double length)
    {
        return Math.round(budget.trailMeter() * length / ROUND) * (long) ROUND;
    }

    /**
     * Get what a blasting line costs.
     * 
     * @param length Its length, in meters.
     * @return The cost, in Flakes.
     */
    public long getBlastCost(double length)
    {
        return Math.round(budget.blastMeter() * length / ROUND) * (long) ROUND;
    }

    /**
     * Get what the overhaul of a lift costs.
     * 
     * @param lift The lift.
     * @return The cost, in Flakes, rounded to thousands.
     */
    public long getOverhaulCost(Lift lift)
    {
        return Math.round(budget.repair().overhaul() * getCost(lift) / ROUND) * (long) ROUND;
    }

    /**
     * Get what the repair of a lift costs.
     * 
     * @param breakdown The lift and what it needs.
     * @return The cost, in Flakes.
     */
    public long getRepairCost(Breakdown breakdown)
    {
        final RepairRules rules = budget.repair();
        final double share = breakdown.serious() ? rules.serious() : rules.brief();
        return Math.round(rules.call() + share * getCost(breakdown.lift()));
    }
}
