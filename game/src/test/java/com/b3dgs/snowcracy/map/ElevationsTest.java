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
package com.b3dgs.snowcracy.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Test {@link Elevations}.
 */
final class ElevationsTest
{
    /** The width of the picture. */
    private static final int WIDTH = 1200;
    /** The height of the picture. */
    private static final int HEIGHT = 700;

    /** The view. */
    private final MapView view = TestArea.open(TestArea.create(Start.EMPTY), WIDTH, HEIGHT);
    /** The ground seen. */
    private final Elevations ground = view.createElevations();

    /**
     * Create the test.
     */
    ElevationsTest()
    {
        super();
    }

    /**
     * Test that the picture is measured with fewer pixels, over all of it.
     */
    @Test
    void testSize()
    {
        assertEquals(2, ground.getStep());
        assertEquals(WIDTH / 2, ground.getWidth());
        assertEquals(HEIGHT / 2, ground.getHeight());
        assertEquals(WIDTH / 2 * HEIGHT / 2, ground.getPixels().length);
        assertTrue(ground.contains(0, 0));
        assertTrue(ground.contains(WIDTH - 0.5, HEIGHT - 0.5));
        assertFalse(ground.contains(-0.5, 0));
        assertFalse(ground.contains(0, HEIGHT));
    }

    /**
     * Test that the altitude is the one of the ground, and that the sky is as high as the summits.
     */
    @Test
    void testAltitude()
    {
        final double x = WIDTH / 2.0;
        final double y = HEIGHT * 0.8;
        final GroundPoint point = view.getGround(x, y);
        final double expected = TestArea.TERRAIN.getAltitude(point.x() / Terrain.SIZE,
                                                             point.y() / Terrain.SIZE);
        assertEquals(expected, ground.getAltitude(x, y), 30);

        final double top = TestArea.TERRAIN.getBase() + TestArea.TERRAIN.getRise();
        assertEquals(top, ground.getAltitude(x, 0), 1);
        assertEquals(0xFFFFFFFF, ground.getPixels()[0], "The sky is blue, high and far");
        assertEquals(0, ground.getPixels()[(int) (y / 2) * WIDTH / 2 + WIDTH / 4] & 0xFF, "The ground is not the sky");
    }

    /**
     * Test that the slopes are measured the way they look at.
     */
    @Test
    void testSlopes()
    {
        final int x = WIDTH / 2;
        final int y = HEIGHT * 7 / 10;
        final GroundPoint point = view.getGround(x, y);
        final double u = point.x() / Terrain.SIZE;
        final double v = point.y() / Terrain.SIZE;
        final double reach = 0.003;
        final double right = TestArea.TERRAIN.getAltitude(u + reach, v) - TestArea.TERRAIN.getAltitude(u - reach, v);
        final double away = TestArea.TERRAIN.getAltitude(u, v + reach) - TestArea.TERRAIN.getAltitude(u, v - reach);
        final double length = 2 * reach * Terrain.SIZE;
        final double size = Math.sqrt(length * length + right * right + away * away);
        final int slope = ground.getSlopes()[y / 2 * WIDTH / 2 + x / 2];
        assertEquals(-right / size, (slope >> 16 & 0xFF) / 127.5 - 1, 0.05);
        assertEquals(-away / size, (slope >> 8 & 0xFF) / 127.5 - 1, 0.05);
    }
}
