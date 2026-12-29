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

import org.junit.jupiter.api.Test;

/**
 * Test {@link Grade}.
 */
final class GradeTest
{
    /**
     * Create the test.
     */
    GradeTest()
    {
        super();
    }

    /**
     * Test the grade of a run by its steepest slope.
     */
    @Test
    void testOf()
    {
        assertEquals(Grade.GREEN, Grade.of(0));
        assertEquals(Grade.GREEN, Grade.of(Grade.GREEN.getSteepest()));
        assertEquals(Grade.BLUE, Grade.of(Grade.GREEN.getSteepest() + 0.1));
        assertEquals(Grade.BLACK, Grade.of(Grade.RED.getSteepest() + 0.1));
        assertEquals(Grade.BLACK, Grade.of(1000));
    }
}
