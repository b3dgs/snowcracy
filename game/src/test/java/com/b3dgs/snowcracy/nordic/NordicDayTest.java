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
package com.b3dgs.snowcracy.nordic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.operation.Status;
import com.b3dgs.snowcracy.season.SeasonRules;

/**
 * Test {@link NordicDay}.
 */
final class NordicDayTest
{
    /** What the trails follow. */
    private static final NordicRules RULES = SeasonRules.load(Game.createResources()).nordic();

    /**
     * Create the test.
     */
    NordicDayTest()
    {
        super();
    }

    /**
     * Create a day.
     * 
     * @param status What the second trail is, the first one being open.
     * @return The day.
     */
    private static NordicDay create(Status status)
    {
        return new NordicDay(RULES,
                             List.of(new NordicDay.State(Status.OPEN, 40, 4000),
                                     new NordicDay.State(status, 10, 6000)));
    }

    /**
     * Test that only the open trails have room, and that more of them bring more people, less and less.
     */
    @Test
    void testKilometers()
    {
        final NordicDay one = create(Status.SNOW);
        final NordicDay two = create(Status.OPEN);

        assertEquals(4, one.getKilometers());
        assertEquals(10, two.getKilometers());
        assertEquals((int) (4 * RULES.room()), one.getRoom());
        final double few = one.getWishes(1000);
        final double many = two.getWishes(1000);
        assertTrue(few > 0 && many > few && many < 2.5 * few, () -> few + " then " + many);
        assertTrue(many < 1000 * RULES.share());
        assertEquals(0, new NordicDay(RULES, List.of()).getWishes(1000));
    }
}
