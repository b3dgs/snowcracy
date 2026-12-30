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
 * Test {@link MapCamera}.
 */
final class MapCameraTest
{
    /** The width of the display. */
    private static final int WIDTH = 1920;
    /** The height of the display. */
    private static final int HEIGHT = 1080;
    /** The duration of a step, in seconds. */
    private static final double STEP = 1.0 / 60;

    /** The camera. */
    private final MapCamera camera = new MapCamera();

    /**
     * Create the test.
     */
    MapCameraTest()
    {
        super();
        camera.setFrame(PictureFrame.of(WIDTH, HEIGHT), WIDTH, HEIGHT);
    }

    /**
     * Let the map come to rest.
     */
    private void rest()
    {
        for (int i = 0; i < 120; i++)
        {
            camera.update(STEP);
        }
        assertFalse(camera.isMoving());
    }

    /**
     * Test that the whole map is shown first, in the middle of a display of another shape.
     */
    @Test
    void testWhole()
    {
        assertEquals(0, camera.getLeft());
        assertEquals(0, camera.getTop());
        assertEquals(1, camera.getScale());
        camera.drag(100, 100);
        assertEquals(0, camera.getLeft(), "The whole map does not move");

        camera.setFrame(PictureFrame.of(2560, HEIGHT), 2560, HEIGHT);
        assertEquals(320, camera.getLeft());
        assertEquals(100, camera.getPictureX(420));
    }

    /**
     * Test that the place under the pointer stays there while the map comes closer, and that it rests at whole pixels.
     */
    @Test
    void testZoom()
    {
        final double x = camera.getPictureX(700);
        final double y = camera.getPictureY(300);
        camera.zoom(2, 700, 300);
        assertTrue(camera.isMoving());
        camera.update(STEP);
        assertTrue(camera.getCloseness() > 1 && camera.getCloseness() < 2);
        assertEquals(x, camera.getPictureX(700), 1.0E-6);
        assertEquals(y, camera.getPictureY(300), 1.0E-6);
        rest();
        assertEquals(2, camera.getLevel());
        assertEquals(2, camera.getCloseness(), 1.0E-9);
        assertEquals(x, camera.getPictureX(700), 0.5);
        assertEquals(Math.rint(camera.getLeft()), camera.getLeft());

        camera.zoom(-1, 700, 300);
        rest();
        assertEquals(Math.sqrt(2), camera.getCloseness(), 1.0E-9);
        camera.zoom(-5, 0, 0);
        rest();
        assertEquals(0, camera.getLevel());
        assertEquals(0, camera.getLeft());
    }

    /**
     * Test the closest look, and that the map always covers the display.
     */
    @Test
    void testLimits()
    {
        camera.zoom(100, 0, 0);
        rest();
        assertEquals(MapCamera.LEVELS - 1, camera.getLevel());
        assertEquals(8, camera.getCloseness(), 1.0E-9);
        camera.drag(10, 20);
        assertEquals(0, camera.getLeft());
        camera.drag(-1.0E6, -1.0E6);
        assertEquals(WIDTH, camera.getPictureX(WIDTH), 1.0E-6);
        assertEquals(HEIGHT, camera.getPictureY(HEIGHT), 1.0E-6);
        camera.drag(100, 50);
        assertEquals(WIDTH - 100 / 8.0, camera.getPictureX(WIDTH), 1.0E-6);

        camera.reset();
        assertEquals(1, camera.getCloseness());
        assertEquals(0, camera.getTop());
    }

    /**
     * Test that the map follows two fingers, then goes to the nearest closeness.
     */
    @Test
    void testPinch()
    {
        camera.pinch(1.9, 900, 500);
        assertEquals(1.9, camera.getCloseness(), 1.0E-9);
        camera.update(STEP);
        assertEquals(1.9, camera.getCloseness(), 1.0E-9, "The fingers hold it");
        assertTrue(camera.isMoving());
        camera.release();
        rest();
        assertEquals(2, camera.getCloseness(), 1.0E-9);
        camera.pinch(100, 900, 500);
        assertEquals(8, camera.getCloseness(), 1.0E-9);
    }

    /**
     * Test that the place in the middle stays there when the display takes another size.
     */
    @Test
    void testResize()
    {
        camera.zoom(4, 1200, 700);
        rest();
        final double x = camera.getPictureX(WIDTH / 2.0) / WIDTH;
        camera.setFrame(PictureFrame.of(WIDTH / 2, HEIGHT / 2), WIDTH / 2, HEIGHT / 2);
        assertEquals(x, camera.getPictureX(WIDTH / 4.0) / (WIDTH / 2), 0.001);
        assertEquals(4, camera.getLevel());
    }

    /**
     * Test that the place where the map will rest is known as soon as it starts to glide, on a side of it too.
     */
    @Test
    void testEnd()
    {
        for (final int x : new int[]
        {
            0, 700, WIDTH
        })
        {
            camera.zoom(2, x, 300);
            camera.update(STEP);
            final double left = camera.getLeft(camera.getLevel());
            final double top = camera.getTop(camera.getLevel());
            rest();
            assertEquals(left, camera.getLeft(), 1);
            assertEquals(top, camera.getTop(), 1);
            assertEquals(camera.getLeft(), camera.getLeft(camera.getLevel()));
        }
    }

    /**
     * Test that the place after the next zoom is known before it, around what the player looks at.
     */
    @Test
    void testNext()
    {
        assertEquals(WIDTH / 2.0, camera.getFocusX());
        camera.zoom(3, 700, 300);
        rest();
        camera.look(1500, 900);
        for (final int steps : new int[]
        {
            2, -1
        })
        {
            final int next = camera.getLevel() + steps;
            final double left = camera.getLeft(next);
            final double top = camera.getTop(next);
            camera.zoom(steps, camera.getFocusX(), camera.getFocusY());
            rest();
            assertEquals(left, camera.getLeft(), 1);
            assertEquals(top, camera.getTop(), 1);
        }
    }

    /**
     * Test that the map slides to a panel beside the first one, and comes back.
     */
    @Test
    void testPanels()
    {
        camera.slide(1);
        rest();
        assertEquals(0, camera.getLeft(), "There is no panel yet");
        camera.setPanels(-1, 1);
        assertEquals(0, camera.getPanel());
        camera.slide(1);
        rest();
        assertEquals(-WIDTH, camera.getLeft());
        assertEquals(1, camera.getPanel());
        assertTrue(camera.isShown(1, 0));
        assertFalse(camera.isShown(0, 0));
        camera.drag(-WIDTH, 0);
        assertEquals(-WIDTH, camera.getLeft(), "The map ends there");
        camera.slide(-1);
        rest();
        assertEquals(WIDTH, camera.getLeft());
        assertEquals(-1, camera.getPanel());
        camera.drag(-WIDTH / 2.0, 0);
        assertTrue(camera.isShown(-1, 0));
        assertTrue(camera.isShown(0, 0));
        camera.setPanels(0, 0);
        assertEquals(0, camera.getLeft());
    }

    /**
     * Test that a panel follows the map, closer as well.
     */
    @Test
    void testFollow()
    {
        camera.setPanels(0, 1);
        final MapCamera panel = new MapCamera();
        camera.drag(-WIDTH / 2.0, 0);
        camera.zoom(2, WIDTH / 2.0, HEIGHT / 2.0);
        rest();
        panel.follow(camera, 1);
        assertEquals(camera.getScale(), panel.getScale());
        assertEquals(camera.getTop(), panel.getTop());
        assertEquals(camera.getPictureX(700) - WIDTH, panel.getPictureX(700), 1.0E-6);
        assertEquals(camera.getLeft(1) + WIDTH * camera.getScale(1), panel.getLeft(1), 1);
        camera.zoom(-2, 0, 0);
        rest();
        camera.slide(0);
        rest();
        assertEquals(0, camera.getLeft());
    }
}
