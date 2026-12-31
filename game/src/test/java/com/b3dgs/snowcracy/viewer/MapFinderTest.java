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
package com.b3dgs.snowcracy.viewer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Test {@link MapFinder}.
 */
final class MapFinderTest
{
    /** The width of the display. */
    private static final int WIDTH = 1280;
    /** The height of the display. */
    private static final int HEIGHT = 720;
    /** The duration of a step, in seconds. */
    private static final double STEP = 1.0 / 60;
    /** The radius of the place, in pixels. */
    private static final double RADIUS = 20;

    /** The camera. */
    private final MapCamera camera = new MapCamera();
    /** The finder. */
    private final MapFinder finder = new MapFinder();

    /**
     * Create the test.
     */
    MapFinderTest()
    {
        super();
        camera.setFrame(PictureFrame.of(WIDTH, HEIGHT), WIDTH, HEIGHT);
    }

    /**
     * Get a place of the picture on the display.
     * 
     * @param x The column on the picture, in pixels.
     * @param y The line on the picture, in pixels.
     * @return The place.
     */
    private MapFinder.Place getPlace(double x, double y)
    {
        return new MapFinder.Place(camera.getLeft() + x * camera.getScale(),
                                   camera.getTop() + y * camera.getScale(),
                                   RADIUS);
    }

    /**
     * Let the map move.
     * 
     * @param x The column of the place on the picture, in pixels.
     * @param y The line of the place on the picture, in pixels.
     * @param room Tells where the map is seen.
     */
    private void run(double x, double y, MapFinder.Room room)
    {
        for (int i = 0; i < 300; i++)
        {
            camera.update(STEP);
            finder.update(STEP, camera, getPlace(x, y), room);
        }
        assertFalse(camera.isMoving());
    }

    /**
     * Test that the map stays as it is when the place is seen, and that the player moves it alone after.
     */
    @Test
    void testSeen()
    {
        finder.start();
        run(400, 600, (x, y) -> true);
        assertTrue(camera.isWhole());

        run(400, 600, (x, y) -> x > 700);
        assertTrue(camera.isWhole(), "It was already seen");
    }

    /**
     * Test that the map comes closer until the place is beside a panel, then only moves.
     */
    @Test
    void testHidden()
    {
        final MapFinder.Room right = (x, y) -> x > 700 && x < 1000;
        finder.start();
        run(600, 600, right);
        assertTrue(getPlace(600, 600).isSeen(right));
        final int level = camera.getLevel();
        assertTrue(level > 0);

        final MapFinder.Room left = (x, y) -> x > 500 && x < 650;
        finder.start();
        run(600, 600, left);
        assertTrue(getPlace(600, 600).isSeen(left));
        assertEquals(level, camera.getLevel());
    }

    /**
     * Test that the player who moves the map stops it.
     */
    @Test
    void testPlayer()
    {
        camera.zoom(2, 0, HEIGHT);
        run(600, 600, (x, y) -> true);
        final MapFinder.Room room = (x, y) -> x < 500;
        finder.start();
        finder.update(STEP, camera, getPlace(600, 600), room);
        finder.update(STEP, camera, getPlace(600, 600), room);
        camera.drag(-10, 0);
        final double left = camera.getLeft();
        run(600, 600, room);
        assertEquals(left, camera.getLeft());
        assertFalse(getPlace(600, 600).isSeen(room));
    }

    /**
     * Test that a place that can be seen nowhere leaves the map as it is.
     */
    @Test
    void testNowhere()
    {
        finder.start();
        run(600, 600, (x, y) -> false);
        assertTrue(camera.isWhole());
    }
}
