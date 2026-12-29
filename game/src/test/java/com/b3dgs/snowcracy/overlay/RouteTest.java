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
package com.b3dgs.snowcracy.overlay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Test {@link Route}.
 */
final class RouteTest
{
    /** A line to the right, then down. */
    private final Route route = new Route(new double[]
    {
        0, 50, 100, 100
    }, new double[]
    {
        0, 0, 0, 100
    }, new boolean[]
    {
        true, true, false, false
    });

    /**
     * Create the test.
     */
    RouteTest()
    {
        super();
    }

    /**
     * Test the place, the direction and the sight along a line, from both ends.
     */
    @Test
    void testGetMark()
    {
        assertEquals(200.0, route.getLength(), 1.0E-9);
        final Route.Mark start = route.getMark(25);
        assertEquals(25.0, start.x(), 1.0E-9);
        assertEquals(0.0, start.angle(), 1.0E-9);
        assertTrue(start.visible());

        final Route.Mark end = route.getMark(150);
        assertEquals(50.0, end.y(), 1.0E-9);
        assertEquals(Math.PI / 2, end.angle(), 1.0E-9);
        assertFalse(end.visible());

        final Route.Mark back = route.reverse().getMark(50);
        assertEquals(50.0, back.y(), 1.0E-9);
        assertEquals(-Math.PI / 2, back.angle(), 1.0E-9);
    }

    /**
     * Test the parts seen and hidden, and the dashes of a part.
     */
    @Test
    void testParts()
    {
        assertTrue(route.isVisible(1));
        assertTrue(route.isVisible(2));
        assertFalse(route.isVisible(3));
        assertEquals(2, route.getPart(2, 3).size());
        final Outline dashes = route.getDashes(2, 3, 10, 10);
        assertEquals(5, dashes.getLines());
        assertEquals(80.0f, dashes.getY(dashes.getStart(4)), 1.0E-3f);
    }
}
