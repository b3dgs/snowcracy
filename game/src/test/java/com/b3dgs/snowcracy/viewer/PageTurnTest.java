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
package com.b3dgs.snowcracy.viewer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Test {@link PageTurn}.
 */
final class PageTurnTest
{
    /** The duration of a step, in seconds. */
    private static final double STEP = 0.1;

    /** The sheet. */
    private final PageTurn page = new PageTurn();

    /**
     * Create the test.
     */
    PageTurnTest()
    {
        super();
    }

    /**
     * Turn for a while.
     * 
     * @param steps The number of steps.
     * @return How many times the display was covered.
     */
    private int turn(int steps)
    {
        int covered = 0;
        for (int i = 0; i < steps; i++)
        {
            covered += page.update(STEP) ? 1 : 0;
        }
        return covered;
    }

    /**
     * Test that the display is covered once in a turn.
     */
    @Test
    void testTurn()
    {
        assertFalse(page.isTurning());
        assertEquals(0, turn(20));
        page.start(true);
        assertTrue(page.isTurning());
        assertTrue(page.isOther());
        assertEquals(1, turn(20));
        assertFalse(page.isTurning());
        page.start(false);
        page.stop();
        assertEquals(0, turn(20));
    }

    /**
     * Test that the player who changes their mind gets the last side they asked for, before and after the display is
     * covered.
     */
    @Test
    void testChange()
    {
        page.start(true);
        assertEquals(0, turn(2));
        page.start(false);
        assertEquals(1, turn(20));
        assertFalse(page.isOther());

        page.start(true);
        assertEquals(1, turn(6));
        page.start(false);
        assertEquals(1, turn(20), "The sheet covers the display again");
        assertFalse(page.isOther());
    }
}
