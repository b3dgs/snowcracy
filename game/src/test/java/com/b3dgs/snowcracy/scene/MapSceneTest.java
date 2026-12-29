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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.composition.GameLaunch;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.input.PointerButton;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.hud.Command;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.planning.Selection;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Resort;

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
    /** The areas asked. */
    private final List<Long> seeds = new ArrayList<>();
    /** What was on them. */
    private final List<Start> starts = new ArrayList<>();
    /** The area that cannot be created. */
    private long broken = -1;
    /** Gives the same ground for all the areas, not painted. */
    private final MapSource source = new MapSource()
    {
        @Override
        public PisteMap create(long seed, Start start)
        {
            seeds.add(Long.valueOf(seed));
            starts.add(start);
            if (seed == broken)
            {
                throw new IllegalStateException("Expected by the test");
            }
            return TestArea.create(start);
        }

        @Override
        public MapView open(PisteMap map, int width, int height)
        {
            return TestArea.open(map, width, height);
        }
    };

    /**
     * Create the test.
     */
    MapSceneTest()
    {
        super();
    }

    /**
     * Start the game with a scene, on a display larger than the frame of the launch.
     * 
     * @return The scene.
     */
    private MapScene start()
    {
        final MapScene scene = new MapScene(launch.getContext(), source);
        launch.start(context -> scene);
        platform.resize(WIDTH, HEIGHT);
        iterate(1);
        return scene;
    }

    /**
     * Draw frames, each followed by the work of the loading workers.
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
     * Press and release a key or a button.
     * 
     * @param scene The scene.
     * @param code The code.
     */
    private void press(MapScene scene, int code)
    {
        scene.getInput().press(code);
        iterate(2);
        scene.getInput().release(code);
        iterate(2);
    }

    /**
     * Click a place of the ground.
     * 
     * @param scene The scene.
     * @param point The place.
     */
    private void click(MapScene scene, GroundPoint point)
    {
        final MapView view = scene.getPlanning().getView();
        final PictureFrame frame = scene.getFrame();
        scene.getInput()
             .setPointer(0,
                         frame.x() + view.getX(point) * frame.scale(),
                         frame.y() + view.getY(point) * frame.scale(),
                         true);
        press(scene, PointerButton.LEFT);
    }

    /**
     * Get the resort of the player.
     * 
     * @param scene The scene.
     * @return The resort.
     */
    private static Resort getResort(MapScene scene)
    {
        return scene.getPlanning().getEditor().getResort();
    }

    /**
     * Place a lift from the town.
     * 
     * @param scene The scene.
     */
    private void placeLift(MapScene scene)
    {
        final GroundPoint town = getResort(scene).stations().get(0).getPoint();
        press(scene, Key.L);
        click(scene, town);
        click(scene, new GroundPoint(town.x(), town.y() + 1500));
        assertEquals(1, getResort(scene).lifts().size());
    }

    /**
     * Get the texture of the map in the last frame: it is drawn after the ground.
     * 
     * @return The texture.
     */
    private int getPicture()
    {
        return renderer.getLastFrame().get(1).getTexture();
    }

    /**
     * Test the count of the steps and the simulated time.
     */
    @Test
    void testUpdate()
    {
        final MapScene scene = new MapScene(launch.getContext(), source);
        scene.enter();
        assertEquals(0L, scene.getSteps());
        scene.update(STEP);
        scene.update(STEP);

        assertEquals(2L, scene.getSteps());
        assertEquals(2 * STEP, scene.getTime());
    }

    /**
     * Test that the notice is shown first, then the map without lift and run, at the size of the display.
     */
    @Test
    void testFrame()
    {
        final MapScene scene = start();
        assertEquals(WIDTH, platform.getLogicalWidth());
        assertEquals(HEIGHT, platform.getLogicalHeight());
        assertFalse(scene.isMapShown());
        assertNull(scene.getPlanning());
        assertTrue(renderer.getLastFrame().size() > 2);

        iterate(5);
        assertTrue(scene.isMapShown());
        assertEquals(List.of(MapScene.FIRST_SEED), seeds);
        assertEquals(List.of(Start.EMPTY), starts);
        assertTrue(getResort(scene).lifts().isEmpty());
        assertEquals(WIDTH, renderer.getTextureWidth(getPicture()));
        assertEquals(HEIGHT, renderer.getTextureHeight(getPicture()));
        launch.close();
    }

    /**
     * Test that a press asks for the next area, and nothing before the first map.
     */
    @Test
    void testNext()
    {
        final MapScene scene = start();
        press(scene, Key.N);
        iterate(2);
        assertEquals(List.of(MapScene.FIRST_SEED), seeds, "A press before the first map asks for nothing");

        final int first = getPicture();
        press(scene, Key.N);
        assertEquals(List.of(MapScene.FIRST_SEED, MapScene.FIRST_SEED + 1), seeds);
        assertNotEquals(first, getPicture());
        assertFalse(renderer.isAlive(first));
        launch.close();
    }

    /**
     * Test that the same area is taken with a generated resort, then empty again.
     */
    @Test
    void testStart()
    {
        final MapScene scene = start();
        iterate(5);
        press(scene, Key.M);
        assertFalse(getResort(scene).lifts().isEmpty());
        press(scene, Key.M);

        assertTrue(getResort(scene).lifts().isEmpty());
        assertEquals(List.of(Start.EMPTY, Start.DEVELOPED, Start.EMPTY), starts);
        assertEquals(1, seeds.stream().distinct().count());
        launch.close();
    }

    /**
     * Test that a lift is placed with clicks, and that the map is drawn again with it, then without it.
     */
    @Test
    void testLift()
    {
        final MapScene scene = start();
        iterate(5);
        final int first = getPicture();
        placeLift(scene);
        final int second = getPicture();
        assertNotEquals(first, second);
        assertFalse(renderer.isAlive(first));

        press(scene, Key.ESCAPE);
        assertEquals(Tool.SELECT, scene.getPlanning().getTool());
        press(scene, Key.U);
        assertTrue(getResort(scene).lifts().isEmpty());
        assertNotEquals(second, getPicture());
        launch.close();
    }

    /**
     * Test that a click on a button does its command, and does not go through to the map.
     */
    @Test
    void testButton()
    {
        final MapScene scene = start();
        iterate(5);
        scene.getInput().setPointer(0, WIDTH - 40, 20, true);
        press(scene, PointerButton.LEFT);

        assertEquals(Tool.LIFT, scene.getPlanning().getTool());
        assertNull(scene.getPlanning().getTarget());
        launch.close();
    }

    /**
     * Test that a plan is lost only when it is asked twice in a short time.
     */
    @Test
    void testConfirmation()
    {
        final MapScene scene = start();
        iterate(5);
        placeLift(scene);

        press(scene, Key.N);
        assertEquals(1, seeds.size());
        press(scene, Key.M);
        assertEquals(1, seeds.size(), "Another command asks again");
        iterate((int) (MapScene.CONFIRMATION * 1.0E9 / FRAME_NANOS) + 2);
        press(scene, Key.M);
        assertEquals(1, seeds.size(), "The confirmation is forgotten");
        press(scene, Key.M);
        assertEquals(2, seeds.size());
        launch.close();
    }

    /**
     * Test that a map that cannot be painted leaves a message, and that the next one is still asked.
     */
    @Test
    void testFailure()
    {
        broken = MapScene.FIRST_SEED;
        final MapScene scene = start();
        iterate(5);
        assertFalse(scene.isMapShown());
        assertEquals(2, renderer.getLastFrame().size());

        press(scene, Key.N);
        assertTrue(scene.isMapShown());

        broken = MapScene.FIRST_SEED + 2;
        press(scene, Key.N);
        assertTrue(scene.isMapShown());
        final int count = renderer.getLastFrame().size();
        press(scene, PointerButton.LEFT);
        assertEquals(count - 1, renderer.getLastFrame().size(), "The message is gone");
        launch.close();
    }

    /**
     * Test that the same area is painted again at another size with what was planned, once the size is steady.
     */
    @Test
    void testResize()
    {
        final MapScene scene = start();
        iterate(5);
        placeLift(scene);
        final Resort resort = getResort(scene);
        final int first = getPicture();
        platform.resize(WIDTH + 100, HEIGHT + 100);
        iterate(2);
        platform.resize(WIDTH * 2, HEIGHT * 2);
        iterate(5);
        assertEquals(first, getPicture());

        iterate((int) (SurfaceWatch.STEADY * 1.0E9 / FRAME_NANOS) + 2);
        assertEquals(List.of(MapScene.FIRST_SEED), seeds);
        assertSame(resort, getResort(scene));
        assertFalse(renderer.isAlive(first));
        assertEquals(WIDTH * 2, renderer.getTextureWidth(getPicture()));
        assertEquals(WIDTH * 2, platform.getLogicalWidth());
        launch.close();
    }

    /**
     * Test that the days pass only once the player lets them, that the snow is drawn again with them, and that what is
     * built stays in winter.
     */
    @Test
    void testDays()
    {
        final MapScene scene = start();
        iterate(5);
        placeLift(scene);
        press(scene, Key.ESCAPE);
        final GameDate first = scene.getSeason().getDate();
        iterate(500);
        assertEquals(first, scene.getSeason().getDate());

        final int picture = getPicture();
        press(scene, Key.DIGIT_7);
        assertFalse(scene.getSeason().isPaused());
        iterate(1500);
        assertTrue(scene.getSeason().isPaused(), "The winter starts");
        assertTrue(scene.getSeason().isWinter());
        assertNotEquals(picture, getPicture());
        assertFalse(renderer.isAlive(picture));

        final GroundPoint town = getResort(scene).stations().get(0).getPoint();
        click(scene, new GroundPoint(town.x(), town.y() + 750));
        assertEquals(new Selection(true, 0), scene.getPlanning().getSelection());
        press(scene, Key.DELETE);
        assertEquals(1, getResort(scene).lifts().size(), "What is built waits for the works");
        launch.close();
    }

    /**
     * Test that another area starts again on the first day.
     */
    @Test
    void testDaysOfNext()
    {
        final MapScene scene = start();
        iterate(5);
        final GameDate first = scene.getSeason().getDate();
        press(scene, Key.SPACE);
        iterate(200);
        assertNotEquals(first, scene.getSeason().getDate());
        press(scene, Key.N);
        assertEquals(first, scene.getSeason().getDate());
        assertTrue(scene.getSeason().isPaused());
        launch.close();
    }

    /**
     * Test that all the textures are released when the scene ends.
     */
    @Test
    void testExit()
    {
        final MapScene scene = start();
        final List<Integer> textures = new ArrayList<>();
        renderer.getLastFrame().forEach(command -> textures.add(command.getTexture()));
        iterate(5);
        press(scene, Key.R);
        renderer.getLastFrame().forEach(command -> textures.add(command.getTexture()));
        launch.close();

        assertFalse(scene.isMapShown());
        textures.forEach(texture -> assertFalse(renderer.isAlive(texture)));
    }

    /**
     * Test that each command has its key, but the types of lifts.
     */
    @Test
    void testControls()
    {
        final int[] keys =
        {
            Key.L, Key.R, Key.DELETE, Key.U, Key.N, Key.M, Key.DIGIT_0, Key.DIGIT_1, Key.DIGIT_2, Key.DIGIT_3, Key.DIGIT_4,
            Key.T, Key.SPACE, Key.DIGIT_5, Key.DIGIT_6, Key.DIGIT_7
        };
        final List<Command> commands = Arrays.stream(Command.values())
                                             .filter(command -> command.getLiftType() == null)
                                             .toList();
        final InputState input = new InputState(Controls.createBindings());
        assertNull(Controls.getPressed(input));
        for (int i = 0; i < keys.length; i++)
        {
            input.press(keys[i]);
            input.advance();
            assertEquals(commands.get(i), Controls.getPressed(input));
            input.release(keys[i]);
            input.advance();
        }
        assertEquals(commands.size(), keys.length);
    }
}
