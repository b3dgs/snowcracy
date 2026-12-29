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
package com.b3dgs.snowcracy.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.composition.GameLaunch;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.Game;

/**
 * Test {@link MapScene}.
 */
final class MapSceneTest
{
    /** Width of the display. */
    private static final int WIDTH = 1280;
    /** Height of the display. */
    private static final int HEIGHT = 800;
    /** Duration of a step, in seconds. */
    private static final double STEP = 0.5;
    /** Duration of a frame of the clock, in nanoseconds. */
    private static final long FRAME_NANOS = 20_000_000L;

    /** The platform, created with a frame smaller than its display. */
    private final HeadlessPlatform platform = new HeadlessPlatform(WIDTH / 2, HEIGHT / 2);
    /** The renderer. */
    private final RecordingBackend renderer = new RecordingBackend();
    /** The simulated time, in nanoseconds. */
    private long nanos;
    /** The launch of the scene. */
    private final GameLaunch launch = new GameLaunch(Game.createOptions(), platform, renderer, () -> nanos);
    /** The seeds of the maps asked. */
    private final List<Long> seeds = new ArrayList<>();

    /**
     * Create the test.
     */
    MapSceneTest()
    {
        super();
    }

    /**
     * Paint a plain map.
     * 
     * @param seed The seed.
     * @param width The width, in pixels.
     * @param height The height, in pixels.
     * @return The pixels.
     */
    private int[] paint(long seed, int width, int height)
    {
        seeds.add(Long.valueOf(seed));
        return new int[width * height];
    }

    /**
     * Start a scene on the display.
     * 
     * @param scene The scene.
     */
    private void start(MapScene scene)
    {
        launch.start(context -> scene);
        platform.resize(WIDTH, HEIGHT);
        iterate(1);
    }

    /**
     * Run some frames, each of one step at least, and what they gave the loading workers.
     * 
     * @param count The number of frames.
     */
    private void iterate(int count)
    {
        for (int i = 0; i < count; i++)
        {
            nanos += FRAME_NANOS;
            platform.iterate();
            platform.getWorkerPool().runAll();
        }
    }

    /**
     * Ask a scene for another map.
     * 
     * @param scene The scene.
     */
    private void press(MapScene scene)
    {
        scene.getInput().press(Key.SPACE);
        iterate(2);
        scene.getInput().release(Key.SPACE);
        iterate(2);
    }

    /**
     * Get the texture of the map of the last frame: the second thing drawn, after the ground.
     * 
     * @return The texture.
     */
    private int getPicture()
    {
        return renderer.getLastFrame().get(1).getTexture();
    }

    /**
     * Test that each update advances the steps and the simulated time.
     */
    @Test
    void testUpdate()
    {
        final MapScene scene = new MapScene(launch.getContext(), this::paint);
        scene.enter();
        assertEquals(0L, scene.getSteps());

        scene.update(STEP);
        scene.update(STEP);

        assertEquals(2L, scene.getSteps());
        assertEquals(2 * STEP, scene.getTime());
    }

    /**
     * Test that the frame has the size of the display, with a notice until the map is painted, then the map over all.
     */
    @Test
    void testFrame()
    {
        final MapScene scene = new MapScene(launch.getContext(), this::paint);
        start(scene);

        assertEquals(WIDTH, platform.getLogicalWidth());
        assertEquals(HEIGHT, platform.getLogicalHeight());
        assertFalse(scene.isMapShown());
        assertTrue(renderer.getLastFrame().size() > 2);

        iterate(5);

        assertTrue(scene.isMapShown());
        assertEquals(List.of(MapScene.FIRST_SEED), seeds);
        assertEquals(2, renderer.getLastFrame().size());
        assertEquals(WIDTH, renderer.getTextureWidth(getPicture()));
        assertEquals(HEIGHT, renderer.getTextureHeight(getPicture()));
        launch.close();
    }

    /**
     * Test that a press gives the map of another area, in place of the one before.
     */
    @Test
    void testNext()
    {
        final MapScene scene = new MapScene(launch.getContext(), this::paint);
        start(scene);
        press(scene);
        iterate(2);
        assertEquals(List.of(MapScene.FIRST_SEED), seeds, "A press before the first map asks for nothing");
        final int first = getPicture();

        press(scene);

        assertEquals(List.of(MapScene.FIRST_SEED, MapScene.FIRST_SEED + 1), seeds);
        assertNotEquals(first, getPicture());
        assertFalse(renderer.isAlive(first));
        launch.close();
    }

    /**
     * Test that a map that cannot be painted leaves a notice, and that a press still gives the next one.
     */
    @Test
    void testFailure()
    {
        final MapScene scene = new MapScene(launch.getContext(), (seed, width, height) ->
        {
            if (seed == MapScene.FIRST_SEED)
            {
                throw new IllegalStateException("Expected by the test");
            }
            return paint(seed, width, height);
        });
        start(scene);
        iterate(5);

        assertFalse(scene.isMapShown());
        assertEquals(2, renderer.getLastFrame().size());

        press(scene);

        assertTrue(scene.isMapShown());
        launch.close();
    }

    /**
     * Test that the map is painted again for another size of the display, once that size is steady.
     */
    @Test
    void testResize()
    {
        final MapScene scene = new MapScene(launch.getContext(), this::paint);
        start(scene);
        iterate(5);
        final int first = getPicture();

        platform.resize(WIDTH + 100, HEIGHT + 100);
        iterate(2);
        platform.resize(WIDTH * 2, HEIGHT * 2);
        iterate(5);

        assertEquals(first, getPicture());

        iterate((int) (SurfaceWatch.STEADY * 1.0E9 / FRAME_NANOS) + 2);

        assertEquals(List.of(MapScene.FIRST_SEED, MapScene.FIRST_SEED), seeds);
        assertFalse(renderer.isAlive(first));
        assertEquals(WIDTH * 2, renderer.getTextureWidth(getPicture()));
        assertEquals(WIDTH * 2, platform.getLogicalWidth());
        launch.close();
    }

    /**
     * Test that the scene releases all its textures.
     */
    @Test
    void testExit()
    {
        final MapScene scene = new MapScene(launch.getContext(), this::paint);
        start(scene);
        final List<Integer> textures = new ArrayList<>();
        renderer.getLastFrame().forEach(command -> textures.add(command.getTexture()));
        iterate(5);
        textures.add(getPicture());

        launch.close();

        assertFalse(scene.isMapShown());
        textures.forEach(texture -> assertFalse(renderer.isAlive(texture)));
    }
}
