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
package com.b3dgs.snowcracy.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Test {@link Hover}.
 */
final class HoverTest
{
    /** The light. */
    private final Hover hover = new Hover();

    /**
     * Create the test.
     */
    HoverTest()
    {
        super();
    }

    /**
     * Get the light on a button.
     * 
     * @param left Its first column.
     * @return The light.
     */
    private double get(double left)
    {
        return hover.getStrength(left, 0, 10, 10);
    }

    /**
     * Test that the light comes in a moment on the button under the pointer only, and starts again on another one.
     */
    @Test
    void testStrength()
    {
        assertEquals(0, get(0));
        hover.update(Command.LIFT, 5, 5, Hover.DURATION);
        assertEquals(0, get(0));
        hover.update(Command.LIFT, 6, 5, Hover.DURATION / 2);
        assertEquals(0.5, get(0), 1.0E-9);
        assertEquals(0, get(10));
        hover.update(Command.LIFT, 6, 5, Hover.DURATION);
        assertEquals(1, get(0));

        hover.update(Command.RUN, 15, 5, Hover.DURATION);
        assertEquals(0, get(0));
        assertEquals(0, get(10));
        hover.update(Command.RUN, 15, 5, Hover.DURATION);
        assertEquals(1, get(10));

        hover.update(null, 15, 5, Hover.DURATION);
        assertEquals(0, get(10));
    }
}
