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
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.resort.CannonLine;
import com.b3dgs.snowcracy.resort.CannonMode;
import com.b3dgs.snowcracy.resort.CannonType;
import com.b3dgs.snowcracy.resort.Path;

/**
 * Test {@link CannonCosts}.
 */
final class CannonCostsTest
{
    /** The costs of the game. */
    private final CannonCosts costs = CannonCosts.load(Game.createResources());

    /**
     * Create the test.
     */
    CannonCostsTest()
    {
        super();
    }

    /**
     * Test that each cannon and each meter of run covered has its price, rounded to the thousand.
     */
    @Test
    void testCost()
    {
        final Path path = TestArea.create(Start.DEVELOPED).getEditor().getResort().runs().get(0).path();
        final int last = path.size() / 2;
        for (final CannonType type : CannonType.values())
        {
            final CannonLine line = new CannonLine(type, CannonMode.AUTOMATIC, path, 5, type.isLine() ? last : 5);
            final CannonCosts.Price price = costs.prices().get(type);
            final double exact = price.cannon() * line.getCount() + price.meter() * line.getReach();
            assertTrue(price.cannon() > 0);
            assertEquals(exact, (double) costs.getCost(line), 500);
            assertEquals(0, costs.getCost(line) % 1000);
        }
    }
}
