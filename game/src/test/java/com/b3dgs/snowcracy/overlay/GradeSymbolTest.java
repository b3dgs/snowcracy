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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.resort.Grade;

/**
 * Test {@link GradeSymbol}.
 */
final class GradeSymbolTest
{
    /** The side of the picture. */
    private static final int SIDE = 24;

    /**
     * Create the test.
     */
    GradeSymbolTest()
    {
        super();
    }

    /**
     * Test that each grade has a shape of its own, so that its color is not needed, and stays in its place.
     */
    @Test
    void testShapes()
    {
        final Set<String> shapes = new HashSet<>();
        for (final Grade grade : Grade.values())
        {
            final Sketch pen = new Sketch(SIDE, SIDE);
            new GradeSymbol(pen).draw(grade, Placement.at(SIDE / 2.0, SIDE / 2.0, 1));
            final int[] pixels = pen.paint(0, 0, SIDE, SIDE, Pause.NONE);
            final StringBuilder shape = new StringBuilder();
            for (int i = 0; i < pixels.length; i++)
            {
                shape.append(pixels[i] == grade.getColor() ? '#' : '.');
                final double reach = Math.max(Math.abs(i % SIDE + 0.5 - SIDE / 2.0), Math.abs(i / SIDE + 0.5 - SIDE / 2.0));
                assertTrue(reach <= GradeSymbol.REACH + 1 || pixels[i] == 0, grade.name());
            }
            assertTrue(shape.indexOf("#") >= 0, grade.name());
            shapes.add(shape.toString());
        }
        assertEquals(Grade.values().length, shapes.size());
    }
}
