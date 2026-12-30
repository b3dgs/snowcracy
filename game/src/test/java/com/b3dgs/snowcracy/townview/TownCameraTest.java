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
package com.b3dgs.snowcracy.townview;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.town.Cell;
import com.b3dgs.snowcracy.town.TownGround;

/**
 * Test how the town is looked at.
 */
final class TownCameraTest
{
    /** The width of the frame. */
    private static final int WIDTH = 1280;
    /** The height of the frame. */
    private static final int HEIGHT = 720;

    /** The camera. */
    private final TownCamera camera = new TownCamera();

    /**
     * Create the test.
     */
    TownCameraTest()
    {
        super();
        camera.setFrame(WIDTH, HEIGHT);
        camera.setCell(camera.getWanted());
    }

    /**
     * Test that the cell under a point is the one drawn there, at each zoom.
     */
    @Test
    void testCell()
    {
        final Cell middle = camera.getCell(WIDTH / 2.0, HEIGHT / 2.0);
        for (int i = 0; i < 6; i++)
        {
            for (int d = -2; d <= 2; d++)
            {
                final int tx = middle.tx() + d;
                final int ty = middle.ty() - d / 2;
                // The middle of a cell, in half cells from the first corner.
                final double x = camera.getX(tx + ty + 1);
                final double y = camera.getY(tx - ty);
                assertEquals(new Cell(tx, ty), camera.getCell(x, y));
            }
            camera.zoom(1, WIDTH / 2.0, HEIGHT / 2.0);
            camera.setCell(camera.getWanted());
        }
    }

    /**
     * Test that the zoom has two ends and keeps the ground under the pointer.
     */
    @Test
    void testZoom()
    {
        final double x = WIDTH * 0.6;
        final double y = HEIGHT * 0.4;
        final Cell pointed = camera.getCell(x, y);
        int steps = 0;
        while (!camera.isClosest())
        {
            final int before = camera.getCell();
            camera.zoom(1, x, y);
            camera.setCell(camera.getWanted());
            assertTrue(camera.getCell() > before);
            final Cell now = camera.getCell(x, y);
            assertTrue(Math.abs(now.tx() - pointed.tx()) + Math.abs(now.ty() - pointed.ty()) <= 1);
            steps++;
        }
        assertTrue(steps > 1);
        camera.zoom(-steps - 9, x, y);
        assertTrue(camera.isWhole());
        assertFalse(camera.isClosest());
    }

    /**
     * Test that the frame stays over the town however far it is dragged.
     */
    @Test
    void testDrag()
    {
        for (final int way : new int[]
        {
            -1, 1
        })
        {
            camera.drag(way * 1.0e6, way * 1.0e6);
            final Cell cell = camera.getCell(WIDTH / 2.0, HEIGHT / 2.0);
            assertTrue(cell.tx() >= 0 && cell.tx() < TownGround.SIZE);
            assertTrue(cell.ty() >= 0 && cell.ty() < TownGround.SIZE);
        }
        assertNull(camera.getCell(1.0e6, 0));
        camera.reset();
        assertTrue(camera.getCell(WIDTH / 2.0, HEIGHT / 2.0).tx() > 0);
    }
}
