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
package com.b3dgs.snowcracy.resort;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;

/**
 * Test {@link Path}.
 */
final class PathTest
{
    /** The points between two points. */
    private static final int STEPS = 4;

    /**
     * Create the test.
     */
    PathTest()
    {
        super();
    }

    /**
     * Test that a bent path passes by the points of the first one, without a jump between them.
     */
    @Test
    void testBend()
    {
        final Path path = TestArea.create(Start.DEVELOPED).getEditor().getResort().runs().get(0).path();
        final Path bent = path.bend(STEPS);
        assertEquals((path.size() - 1) * STEPS + 1, bent.size());
        for (int i = 0; i < path.size(); i++)
        {
            assertEquals(0, path.getPoint(i).getDistance(bent.getPoint(i * STEPS)), 1.0E-6);
        }
        for (int i = 1; i < bent.size(); i++)
        {
            final int from = (i - 1) / STEPS;
            final double length = path.getPoint(from).getDistance(path.getPoint(from + 1));
            assertTrue(bent.getPoint(i - 1).getDistance(bent.getPoint(i)) < length);
        }
    }
}
