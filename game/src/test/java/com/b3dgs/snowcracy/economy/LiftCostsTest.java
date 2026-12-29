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
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.resort.LiftType;

/**
 * Test {@link LiftCosts}.
 */
final class LiftCostsTest
{
    /** The length of the checks, in meters. */
    private static final double LENGTH = 1000;

    /** The costs of the game. */
    private final LiftCosts costs = LiftCosts.load(Game.createResources());

    /**
     * Create the test.
     */
    LiftCostsTest()
    {
        super();
    }

    /**
     * Test that a cost is the one of the stations, of the line and of the middle, rounded to the thousand.
     */
    @Test
    void testCost()
    {
        final LiftCosts.Price price = costs.prices().get(LiftType.CHAIR_4);
        final double straight = price.stations() + price.meter() * LENGTH;

        assertEquals(straight, costs.getCost(LiftType.CHAIR_4, LENGTH, false));
        assertEquals(straight + price.middle(), costs.getCost(LiftType.CHAIR_4, LENGTH, true));
        assertEquals(0, costs.getCost(LiftType.ROPE_TOW, 123.4, false) % 1000);
    }

    /**
     * Test that a more modern type of the same family costs more, for the same length.
     */
    @Test
    void testOrder()
    {
        for (int i = 1; i < LiftType.values().length; i++)
        {
            final LiftType before = LiftType.values()[i - 1];
            final LiftType after = LiftType.values()[i];
            if (before.getFamily() == after.getFamily())
            {
                assertTrue(costs.getCost(before, LENGTH, false) < costs.getCost(after, LENGTH, false));
            }
        }
    }
}
