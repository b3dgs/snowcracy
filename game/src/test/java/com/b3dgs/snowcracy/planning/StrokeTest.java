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
package com.b3dgs.snowcracy.planning;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.testsupport.RecordingBackend;

/**
 * Test {@link Stroke}.
 */
final class StrokeTest
{
    /** The size of the view. */
    private static final int SIZE = 1000;
    /** The accuracy. */
    private static final double DELTA = 1.0E-9;

    /**
     * Create the test.
     */
    StrokeTest()
    {
        super();
    }

    /**
     * Draw a line.
     * 
     * @param stroke The line.
     * @param scale The pixels of the display for one of the map.
     * @return The number of pieces.
     */
    private static int draw(Stroke stroke, double scale)
    {
        final CommandBuffer commands = new CommandBuffer(SIZE, SIZE, 64);
        stroke.draw(commands, new Shapes(new RecordingBackend().getTextureStore()), 0, 0, scale, 1);
        return commands.size();
    }

    /**
     * Test the end of a line from a place on it.
     */
    @Test
    void testEnd()
    {
        final Stroke line = new Stroke(0, 1, new double[]
        {
            0, 30, 30
        }, new double[]
        {
            0, 0, 10
        });
        assertArrayEquals(new double[]
        {
            20, 0, 1
        }, line.cut(0.5), DELTA);
        assertArrayEquals(new double[]
        {
            30, 5, 1
        }, line.getEnd(0.5).cut(0.75), 1);
        assertEquals(2, draw(line, 1));
        assertEquals(1, draw(line.getEnd(0.9), 1));
    }

    /**
     * Test that the dashes of any length come to an end, whatever the rounding.
     */
    @Test
    void testDashes()
    {
        assertTimeoutPreemptively(Duration.ofSeconds(20), () ->
        {
            final int points = 20;
            final double[] xs = new double[points];
            for (int i = 1; i < points; i++)
            {
                xs[i] = xs[i - 1] + 31.7 * i;
            }
            final Stroke line = new Stroke(0, 1, xs, new double[points]);
            line.setDashed();
            for (int i = 1; i < 300; i++)
            {
                final double scale = i / 97.0;
                final int pieces = draw(line, scale);
                assertTrue(pieces > 0);
                // A dash every 12 pixels, each cut by the points inside.
                assertTrue(pieces <= points + xs[points - 1] * scale / 12 + 1, () -> "Too many pieces: " + pieces);
            }
        });
    }
}
