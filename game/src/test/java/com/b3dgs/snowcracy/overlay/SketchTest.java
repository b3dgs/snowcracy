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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.numeric.Pause;

/**
 * Test {@link Sketch} and {@link Plate}.
 */
final class SketchTest
{
    /** The side of the drawing, in pixels. */
    private static final int SIDE = 60;
    /** The side of a part, in pixels. */
    private static final int PART = 20;

    /** The drawing. */
    private final Sketch sketch = new Sketch(SIDE, SIDE);

    /**
     * Create the test.
     */
    SketchTest()
    {
        super();
        sketch.draw(Outline.line(5, 5, 38, 30), Placement.NONE, 5, 0x80FF0000);
        sketch.fill(Outline.circle(9), Placement.at(20, 21, 1), 0xFF14161E);
    }

    /**
     * Test that the parts fit together: each pixel is the one of the whole drawing.
     */
    @Test
    void testParts()
    {
        final int[] whole = sketch.paint(0, 0, SIDE, SIDE, Pause.NONE);
        for (int i = 0; i < 4; i++)
        {
            final int left = i % 2 * PART;
            final int top = i / 2 * PART;
            final int[] part = sketch.paint(left, top, PART, PART, Pause.NONE);
            for (int j = 0; j < part.length; j++)
            {
                assertEquals(whole[(top + j / PART) * SIDE + left + j % PART], part[j]);
            }
        }
        assertEquals(SIDE, sketch.getWidth());
        assertEquals(SIDE, sketch.getHeight());
    }

    /**
     * Test that a part with nothing on it has no pixels.
     */
    @Test
    void testEmpty()
    {
        assertNull(sketch.paint(2 * PART, 2 * PART, PART, PART, Pause.NONE));
        assertNotNull(sketch.paint(PART, PART, PART, PART, Pause.NONE));
    }

    /**
     * Test that a plate is the part of the drawing in its box.
     */
    @Test
    void testPlate()
    {
        final Plate plate = new Plate(sketch, new Box(10.5, 11, 20, 20), Pause.NONE);
        assertEquals(9, plate.getX());
        assertEquals(10, plate.getY());
        assertEquals(23, plate.getWidth());
        assertEquals(22, plate.getHeight());
        assertEquals(0xFF14161E, plate.getPixels()[(21 - 10) * plate.getWidth() + 20 - 9]);
    }
}
