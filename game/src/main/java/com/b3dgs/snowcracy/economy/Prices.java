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
import com.b3dgs.snowcracy.operation.Works;
import com.b3dgs.snowcracy.resort.Lift;

/**
 * All that has a price in the resort.
 * 
 * @param lifts The prices of the lifts.
 * @param cannons The prices of the snow cannons.
 * @param budget The price of the runs, and what the money follows.
 */
public record Prices(LiftCosts lifts, CannonCosts cannons, BudgetRules budget)
{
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
     * Create the money of a resort.
     * 
     * @param works What is built.
     * @param built Whether the resort is already built at the start.
     * @return The budget.
     */
    public Budget create(Works works, boolean built)
    {
        return new Budget(this, works, built);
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
     * Get what it costs to build a run.
     * 
     * @param length Its length, in meters.
     * @return The cost, in Flakes, rounded to the thousand.
     */
    public long getRunCost(double length)
    {
        return Math.round(budget.runMeter() * length / ROUND) * (long) ROUND;
    }
}
