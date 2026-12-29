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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.Game;

/**
 * Test {@link LineLabel}.
 */
final class LineLabelTest
{
    /** The width of the picture. */
    private static final int WIDTH = 200;
    /** The height of the picture. */
    private static final int HEIGHT = 200;

    /** What the names are drawn with. */
    private final Sheet sheet = new Sheet(new Sketch(WIDTH, HEIGHT),
                                          Fonts.load(Game.createResources()),
                                          null,
                                          new Room(WIDTH, HEIGHT),
                                          1,
                                          1,
                                          null,
                                          null);
    /** The labels. */
    private final LineLabel label = new LineLabel(sheet, sheet.fonts().bold(), Sheet.BLACK, 5);

    /**
     * Create a line of points all seen.
     * 
     * @param points The column and the line of each point.
     * @return The line.
     */
    private static Route createRoute(double... points)
    {
        final double[] xs = new double[points.length / 2];
        final double[] ys = new double[xs.length];
        final boolean[] visible = new boolean[xs.length];
        for (int i = 0; i < xs.length; i++)
        {
            xs[i] = points[2 * i];
            ys[i] = points[2 * i + 1];
            visible[i] = true;
        }
        return new Route(xs, ys, visible);
    }

    /**
     * Create the test.
     */
    LineLabelTest()
    {
        super();
    }

    /**
     * Test that a name takes its place over a line, so that a second one finds another place or none.
     */
    @Test
    void testPlaces()
    {
        final Route route = createRoute(20, 100, 180, 100);
        assertTrue(label.write(route, "Marmot", 12, 0.5));
        assertFalse(sheet.room().isFree(Box.around(100, 90, 4)));
        assertTrue(sheet.room().isFree(Box.around(100, 110, 4)));

        assertFalse(label.write(route, "Ibex", 12, 0.5, 0.6));
    }

    /**
     * Test that a line to the left gives a name read from left to right, over it.
     */
    @Test
    void testLeft()
    {
        assertTrue(label.write(createRoute(180, 100, 20, 100), "Marmot", 12, 0.5));
        assertFalse(sheet.room().isFree(Box.around(100, 90, 4)));
        assertTrue(sheet.room().isFree(Box.around(100, 110, 4)));
    }

    /**
     * Test that no name is written on a line too short or too bent.
     */
    @Test
    void testNoPlace()
    {
        assertFalse(label.write(createRoute(20, 100, 60, 100), "Marmot", 12, 0.5));
        assertFalse(label.write(createRoute(60, 100, 100, 100, 100, 60, 60, 60, 60, 20), "Marmot", 12, 0.5));
        assertTrue(sheet.room().isFree(Box.around(100, 90, 40)));
    }
}
