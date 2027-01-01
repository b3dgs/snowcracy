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
package com.b3dgs.snowcracy.fleet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.season.SeasonRules;

/**
 * Test {@link Fleet} and {@link FleetRules}.
 */
final class FleetTest
{
    /** The rules of the game. */
    private static final FleetRules RULES = SeasonRules.load(Game.createResources()).fleet();

    /** The money. */
    private long cash = 2 * RULES.price();
    /** The places in the garages. */
    private int places = 3;
    /** The groomers. */
    private final Fleet fleet = new Fleet(RULES, () -> places, price -> price <= cash, price -> cash -= price);

    /**
     * Create the test.
     */
    FleetTest()
    {
        super();
    }

    /**
     * Test the groomers a resort needs: one for each 10 km of runs.
     */
    @Test
    void testNeeded()
    {
        assertEquals(0, RULES.getNeeded(0));
        assertEquals(1, RULES.getNeeded(0.5));
        assertEquals(1, RULES.getNeeded(10));
        assertEquals(2, RULES.getNeeded(10.1));
        assertEquals(3, RULES.getNeeded(30));
        assertEquals(6, RULES.getNeeded(60));
        assertEquals(10, RULES.getNeeded(100));

        fleet.start(1);
        fleet.setRuns(30);
        assertEquals(3, fleet.getNeeded());
        assertEquals(2, fleet.getMissing());
        fleet.setRuns(5);
        assertEquals(0, fleet.getMissing());
    }

    /**
     * Test that a groomer needs money and a place, works from the next night with two drivers, and is sold for half of
     * its price.
     */
    @Test
    void testBuy()
    {
        fleet.start(1);
        fleet.pass();
        assertEquals(10, fleet.getLastReach());
        assertTrue(fleet.buy());
        assertEquals(RULES.price(), cash);
        assertEquals(2, fleet.getCount());
        assertEquals(4, fleet.getDrivers());
        assertEquals(20, fleet.getReach());
        assertEquals(10, fleet.getLastReach(), "It did not work in the last night");
        fleet.pass();
        assertEquals(20, fleet.getLastReach());
        assertEquals(2 * RULES.price(), fleet.getValue());

        places = 2;
        assertFalse(fleet.hasPlace());
        assertFalse(fleet.buy(), "No place");
        places = 6;
        assertTrue(fleet.buy());
        assertEquals(0, cash);
        assertFalse(fleet.isBuyable());
        assertFalse(fleet.buy(), "No money");
        assertEquals(3, fleet.getCount());

        final int changes = fleet.getChanges();
        assertTrue(fleet.sell());
        assertEquals(RULES.price() / 2, cash);
        assertTrue(fleet.getChanges() > changes);
        assertTrue(fleet.sell());
        assertTrue(fleet.sell());
        assertFalse(fleet.sell(), "None is left");
        assertEquals(0, fleet.getReach());
    }
}
