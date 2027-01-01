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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.audio.FakeAudioBackend;
import com.b3dgs.lionengine.audio.PcmBuffer;
import com.b3dgs.lionengine.composition.GameLaunch;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.input.PointerButton;
import com.b3dgs.lionengine.platform.PlatformEvent;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.ResourceException;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.ResourceProvider;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.SaveStore;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.calendar.Pace;
import com.b3dgs.snowcracy.economy.Budget;
import com.b3dgs.snowcracy.guide.Advice;
import com.b3dgs.snowcracy.economy.Solvency;
import com.b3dgs.snowcracy.hud.Command;
import com.b3dgs.snowcracy.hud.InnerHud;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.map.Neighbor;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.operation.Automation;
import com.b3dgs.snowcracy.operation.Orders;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.Selection;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Station;
import com.b3dgs.snowcracy.season.Notice;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.snowpark.Feature;
import com.b3dgs.snowcracy.snowpark.ParkEditor;
import com.b3dgs.snowcracy.snowpark.TestPark;
import com.b3dgs.snowcracy.staff.Staff;
import com.b3dgs.snowcracy.terrain.MapSettings;
import com.b3dgs.snowcracy.town.StructureType;
import com.b3dgs.snowcracy.town.TownEditor;
import com.b3dgs.snowcracy.town.TownPlanning;
import com.b3dgs.snowcracy.viewer.MapCamera;
import com.b3dgs.snowcracy.viewer.MapViewer;
import com.b3dgs.snowcracy.viewer.Workers;

/**
 * Test {@link MapScene}.
 */
final class MapSceneTest
{
    /** More than the duration of an effect, in frames of the sound output. */
    private static final int LONGEST_EFFECT = 480_000;
    /** Width of the display. */
    private static final int WIDTH = 1280;
    /** Height of the display. */
    private static final int HEIGHT = 800;
    /** Duration of a step, in seconds. */
    private static final double STEP = 0.5;
    /** The setting of the resort at the start, after the presets, the mountains and the number. */
    private static final int DEVELOPMENT = 3;
    /** Duration of a frame of the clock, in nanoseconds. */
    private static final long FRAME_NANOS = 20_000_000L;

    /** The platform, created with a frame smaller than its display. */
    private HeadlessPlatform platform = new HeadlessPlatform(WIDTH / 2, HEIGHT / 2);
    /** The renderer. */
    private final RecordingBackend renderer = new RecordingBackend();
    /** The simulated time, in nanoseconds. */
    private long nanos;
    /** The launch of the scene. */
    private final GameLaunch launch = new GameLaunch(Game.createOptions(), platform, renderer, () -> nanos);
    /** Where the game is saved. */
    private final SaveStore store = new SaveStore(new MemoryProvider());
    /** The areas asked. */
    private final List<Long> seeds = new ArrayList<>();
    /** What was on them. */
    private final List<Start> starts = new ArrayList<>();
    /** The number of neighbors created. */
    private int neighbors;
    /** Whether the neighbors cannot be created. */
    private boolean lost;
    /** The area that cannot be created. */
    private long broken = -1;
    /** Whether the neighbors are free mountains. */
    private boolean free;
    /** Gives the same ground for all the areas, not painted. */
    private final MapSource source = new MapSource()
    {
        @Override
        public PisteMap create(MapSettings settings, Start start)
        {
            final long seed = settings.seed();
            seeds.add(Long.valueOf(seed));
            starts.add(start);
            if (seed == broken)
            {
                throw new IllegalStateException("Expected by the test");
            }
            return TestArea.create(start);
        }

        @Override
        public PisteMap create(PisteMap map, Neighbor neighbor)
        {
            neighbors++;
            if (lost)
            {
                throw new IllegalStateException("Expected by the test");
            }
            return map.createNeighbor(free ? new Neighbor(neighbor.side(),
                                                          neighbor.far(),
                                                          neighbor.settings(),
                                                          neighbor.name(),
                                                          0)
                                           : neighbor);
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
        return start(launch);
    }

    /**
     * Start a game with a scene, on a display larger than the frame of the launch.
     * 
     * @param game The launch.
     * @return The scene.
     */
    private MapScene start(GameLaunch game)
    {
        final MapScene scene = new MapScene(game.getContext(), new Workers(game.getContext()), source, true);
        game.start(context -> scene);
        platform.resize(WIDTH, HEIGHT);
        iterate(1);
        return scene;
    }

    /**
     * Open a game with its saves.
     * 
     * @param saves The saves.
     * @return The launch.
     */
    private GameLaunch open(SaveStore saves)
    {
        platform = new HeadlessPlatform(WIDTH / 2, HEIGHT / 2);
        final GameLaunch game = new GameLaunch(Game.createOptions(), platform, new RecordingBackend(), () -> nanos);
        game.openStorage((name, log, limit) -> saves);
        return game;
    }

    /**
     * Read a file of the saves.
     * 
     * @param key The file.
     * @return Its content.
     */
    private byte[] read(ResourceKey key)
    {
        return store.read(key, (name, data) -> data);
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
     * Start a new game on the next mountain.
     * 
     * @param scene The scene.
     */
    private void startNext(MapScene scene)
    {
        press(scene, Key.N);
        press(scene, Key.ENTER);
    }

    /**
     * Start a new game with a resort already built.
     * 
     * @param scene The scene.
     */
    private void startDeveloped(MapScene scene)
    {
        press(scene, Key.N);
        for (int i = 0; i < DEVELOPMENT; i++)
        {
            press(scene, Key.DOWN);
        }
        scene.getInput().press(Key.RIGHT);
        iterate((int) (2.0E9 / FRAME_NANOS));
        scene.getInput().release(Key.RIGHT);
        press(scene, Key.ENTER);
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
        final MapCamera camera = scene.getViewer().getCamera();
        scene.getInput()
             .setPointer(0,
                         camera.getLeft() + view.getX(point) * camera.getScale(),
                         camera.getTop() + view.getY(point) * camera.getScale(),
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
        final GroundPoint top = new GroundPoint(town.x(), town.y() + 1500);
        click(scene, top);
        assertTrue(getResort(scene).lifts().isEmpty());
        click(scene, top);
        assertEquals(1, getResort(scene).lifts().size());
    }

    /**
     * Test that the first frame reads no picture: the page of a browser stands still until it ends. The loading workers
     * read them.
     */
    @Test
    void testFirstFrame()
    {
        final Resources resources = Game.createResources();
        final List<String> pictures = new ArrayList<>();
        final Resources watched = new Resources(new ResourceProvider()
        {
            @Override
            public boolean has(ResourceKey key)
            {
                return resources.exists(key);
            }

            @Override
            public InputStream open(ResourceKey key)
            {
                if (key.path().startsWith("images/"))
                {
                    pictures.add(key.path());
                }
                return resources.open(key);
            }
        });
        final GameLaunch game = new GameLaunch(Game.createOptions(watched), platform, renderer, () -> nanos);
        final MapScene scene = new MapScene(game.getContext(), new Workers(game.getContext()), source, true);
        game.start(context -> scene);
        platform.iterate();
        assertEquals(List.of(), pictures);

        iterate(10);
        assertTrue(scene.isMapShown());
        assertEquals(1, pictures.stream().filter("images/visitors/skiers.png"::equals).count());
    }

    /**
     * Test that the fog, whose shader is prepared when it is first drawn, waits for the second frame of the map.
     */
    @Test
    void testFogAfterFirstFrame()
    {
        final MapScene scene = new MapScene(launch.getContext(), new Workers(launch.getContext()), source, true);
        launch.start(context -> scene);
        while (!scene.isMapShown())
        {
            iterate(1);
        }
        assertEquals(0, countFog(), "The first frame");
        iterate(1);
        assertEquals(2, countFog(), "Behind and in front of the runs");
    }

    /**
     * Count the pictures of the fog in the last frame.
     * 
     * @return The count.
     */
    private long countFog()
    {
        return renderer.getLastFrame()
                       .stream()
                       .filter(command -> command.getMaterial() != null)
                       .map(command -> command.getMaterial().shader().getFragmentShader().path())
                       .filter("shaders/fog.frag"::equals)
                       .count();
    }

    /**
     * Get the first picture over the ground and its fog.
     * 
     * @return The texture.
     */
    private int getOver()
    {
        // The light, the sky and the fog are between the two.
        int index = 2;
        while (renderer.getLastFrame().get(index).getMaterial() != null)
        {
            index++;
        }
        return renderer.getLastFrame().get(index).getTexture();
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
        final MapScene scene = new MapScene(launch.getContext(), new Workers(launch.getContext()), source, true);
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
        startNext(scene);
        iterate(2);
        assertEquals(List.of(MapScene.FIRST_SEED), seeds, "A press before the first map asks for nothing");

        final int first = getPicture();
        startNext(scene);
        assertEquals(List.of(MapScene.FIRST_SEED, MapScene.FIRST_SEED + 1), seeds);
        assertNotEquals(first, getPicture());
        assertFalse(renderer.isAlive(first));
        launch.close();
    }

    /**
     * Test that a game starts with a resort already built, then without, and that it can be left as it is.
     */
    @Test
    void testStart()
    {
        final MapScene scene = start();
        iterate(5);
        press(scene, Key.N);
        press(scene, Key.ESCAPE);
        assertEquals(1, seeds.size());
        startDeveloped(scene);
        assertFalse(getResort(scene).lifts().isEmpty());

        // The settings of the game are kept for the next one.
        startNext(scene);
        assertEquals(List.of(Start.EMPTY, Start.DEVELOPED, Start.DEVELOPED), starts);
        launch.close();
    }

    /**
     * Test that the days wait while a game is prepared.
     */
    @Test
    void testSettingsStopTime()
    {
        final MapScene scene = start();
        iterate(5);
        press(scene, Key.SPACE);
        press(scene, Key.N);
        final double before = scene.getSeason().getTime();
        iterate(100);
        assertEquals(before, scene.getSeason().getTime());
        press(scene, Key.ESCAPE);
        assertTrue(scene.getSeason().getTime() > before);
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
        final int ground = getPicture();
        final int first = getOver();
        placeLift(scene);
        final int second = getOver();
        assertEquals(ground, getPicture());
        assertNotEquals(first, second);
        assertFalse(renderer.isAlive(first));

        press(scene, Key.ESCAPE);
        assertEquals(Tool.SELECT, scene.getPlanning().getTool());
        press(scene, Key.U);
        assertTrue(getResort(scene).lifts().isEmpty());
        assertNotEquals(second, getOver());
        launch.close();
    }

    /**
     * Test that a new player is guided until the note is closed, that it is kept, and that who already played is not.
     */
    @Test
    void testGuide()
    {
        launch.openStorage((name, log, limit) -> store);
        final MapScene scene = start();
        iterate(100);
        assertEquals(Advice.LIFT, scene.getGuide().getGuide().getAdvice());
        final int marked = renderer.getLastFrame().size();
        press(scene, Key.A);
        iterate(5);
        assertTrue(renderer.getLastFrame().size() < marked, "Another page is what the player looks at");
        press(scene, Key.A);
        placeLift(scene);
        assertEquals(Advice.RUN, scene.getGuide().getGuide().getAdvice());
        press(scene, Key.ESCAPE);
        // The note is left of the buttons.
        for (int i = 0; i < WIDTH * HEIGHT / 100 && scene.getGuide().getGuide().isOn(); i++)
        {
            final int x = i % (WIDTH / 10) * 10;
            final int y = i / (WIDTH / 10) * 10;
            if (scene.getGuide().isClosed(x, y))
            {
                scene.getInput().setPointer(0, x, y, true);
                press(scene, PointerButton.LEFT);
            }
        }
        assertFalse(scene.getGuide().getGuide().isOn());
        assertNull(scene.getGuide().getGuide().getAdvice());
        launch.close();

        final GameLaunch second = open(store);
        assertFalse(start(second).getGuide().getGuide().isOn());
        second.close();

        final SaveStore old = new SaveStore(new MemoryProvider());
        old.write(AutoSave.KEY, read(AutoSave.KEY));
        final MapScene played = start(open(old));
        assertTrue(played.getGuide().getGuide().isOn());
        iterate(5);
        assertFalse(played.getGuide().getGuide().isOn(), "This player started before there was a guide");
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

        startNext(scene);
        assertEquals(1, seeds.size());
        iterate((int) (Confirmation.DURATION * 1.0E9 / FRAME_NANOS) + 2);
        press(scene, Key.ENTER);
        assertEquals(1, seeds.size(), "The confirmation is forgotten");
        press(scene, Key.ENTER);
        assertEquals(2, seeds.size());
        launch.close();
    }

    /**
     * Test that the player hears what is done on the map and in the town, from the first sounds that are read, and that
     * the volumes are shown and kept.
     */
    @Test
    void testSound()
    {
        final GameLaunch game = open(store);
        final FakeAudioBackend speaker = new FakeAudioBackend(game.getInbox());
        game.setAudioBackend(speaker);
        final MapScene scene = start(game);
        iterate(100);
        assertFalse(speaker.getPlayingVoices().isEmpty(), "The wind");
        int played = speaker.getPlayed().size();
        placeLift(scene);
        assertTrue(speaker.getPlayed().size() >= played + 4, "The tool, two points and the lift");
        final PcmBuffer lift = speaker.getPlayed().get(speaker.getPlayed().size() - 1);
        press(scene, Key.L);
        press(scene, Key.U);
        assertTrue(getResort(scene).lifts().isEmpty());
        final PcmBuffer erased = speaker.getPlayed().get(speaker.getPlayed().size() - 1);
        assertNotSame(lift, erased);
        press(scene, Key.U);
        assertNotSame(erased, speaker.getPlayed().get(speaker.getPlayed().size() - 1), "Nothing to undo");

        press(scene, Key.M);
        press(scene, Key.T);
        press(scene, Key.M);
        played = speaker.getPlayed().size();
        press(scene, Key.PAGE_UP);
        assertEquals(played, speaker.getPlayed().size(), "Nothing beside the town");
        press(scene, Key.M);
        assertEquals(played + 1, speaker.getPlayed().size());
        press(scene, Key.T);
        scene.exit();
        speaker.advance(LONGEST_EFFECT);
        assertEquals(0, speaker.getPlayingCount(), "Nothing is left once the scene ends");
        game.close();
    }

    /**
     * Test that the game ends at once when it is saved.
     */
    @Test
    void testEnd()
    {
        final MapScene scene = start();
        iterate(5);
        placeLift(scene);

        scene.getInput().press(Key.Q);
        iterate(1);
        assertFalse(launch.getContext().getWiring().getLoop().isRunning());
        launch.close();
    }

    /**
     * Test that the game that cannot be saved ends only when it is asked twice in a short time.
     */
    @Test
    void testEndNotSaved()
    {
        final GameLaunch other = open(SaveStore.createOff(SaveStore.DEFAULT_READ_LIMIT));
        final MapScene scene = start(other);
        iterate(5);

        press(scene, Key.Q);
        iterate((int) (Confirmation.DURATION * 1.0E9 / FRAME_NANOS) + 2);
        press(scene, Key.Q);
        assertTrue(other.getContext().getWiring().getLoop().isRunning(), "The confirmation is forgotten");
        scene.getInput().press(Key.Q);
        iterate(1);
        assertFalse(other.getContext().getWiring().getLoop().isRunning());
        other.close();
    }

    /**
     * Test that the next start goes on with the lift, the day and the hour of the last one, the time stopped.
     */
    @Test
    void testContinue()
    {
        launch.openStorage((name, log, limit) -> store);
        final MapScene scene = start();
        iterate(5);
        placeLift(scene);
        press(scene, Key.ESCAPE);
        press(scene, Key.SPACE);
        iterate(200);
        final double hour = scene.getSeason().getTime();
        assertTrue(scene.getSeason().getTime() > scene.getSeason().getRules().calendar().start().number());
        launch.close();

        final MapScene again = start(open(store));
        iterate(5);
        assertEquals(getResort(scene).lifts(), getResort(again).lifts());
        assertEquals(hour, again.getSeason().getTime());
        assertTrue(again.getSeason().isPaused());
        assertEquals(List.of(MapScene.FIRST_SEED, MapScene.FIRST_SEED), seeds);

        startNext(again);
        assertEquals(2, seeds.size(), "The lift would be lost");
    }

    /**
     * Test that the town is shown in place of the map, that a building is placed there, and that it is saved.
     */
    @Test
    void testTown()
    {
        launch.openStorage((name, log, limit) -> store);
        final MapScene scene = start();
        iterate(5);
        press(scene, Key.T);
        assertTrue(scene.getPlaces().town().isOpen());
        assertTrue(scene.getPlaces().town().getView().isReady());
        final TownPlanning planning = scene.getPlaces().town().getPlanning();
        final TownEditor town = scene.getSeason().getTownEditor();
        planning.choose(StructureType.CHALETS);
        for (int i = 0; i < 100 && town.getPlanned() == 0; i++)
        {
            scene.getInput().setPointer(0, WIDTH / 4.0 + i % 10 * 40, HEIGHT / 3.0 + i / 10 * 25.0, true);
            press(scene, PointerButton.LEFT);
        }
        assertTrue(town.getPlanned() > 0);
        assertEquals(town.getPlanned(), scene.getSeason().getBudget().getPlanned(getResort(scene)));
        press(scene, Key.ESCAPE);
        assertFalse(planning.isPlacing());
        press(scene, Key.T);
        assertFalse(scene.getPlaces().town().isOpen());
        launch.close();

        final MapScene again = start(open(store));
        iterate(5);
        assertEquals(town.getPlanned(), again.getSeason().getTownEditor().getPlanned());
        startNext(again);
        assertEquals(2, seeds.size(), "The building would be lost");
    }

    /**
     * Test that a bankrupt resort leaves the town for the map, stays so in the saved game, and that a new game then
     * starts without asking twice.
     */
    @Test
    void testBankrupt()
    {
        launch.openStorage((name, log, limit) -> store);
        final MapScene scene = start();
        iterate(5);
        final Season season = scene.getSeason();
        final Solvency bank = season.getBudget().getTreasury().getSolvency();
        while (bank.getLastDay() == null || season.getDate().number() < bank.getLastDay().number())
        {
            if (season.isPaused())
            {
                TestArea.setCash(season, -50_000_000);
                season.setSpeed(0);
            }
            TestArea.pass(season);
        }
        press(scene, Key.T);
        assertTrue(scene.getPlaces().town().isOpen());
        season.setSpeed(2);
        iterate(300);
        assertTrue(season.getBudget().isLost());
        assertFalse(scene.getPlaces().town().isOpen());
        launch.close();

        final MapScene again = start(open(store));
        iterate(5);
        assertTrue(again.getSeason().getBudget().isLost());
        press(again, Key.SPACE);
        assertTrue(again.getSeason().isPaused());
        startNext(again);
        assertEquals(3, seeds.size(), "Nothing is left to lose");
    }

    /**
     * Test that the area shown last is saved, with its start. The ground is the same for all the areas of this test.
     */
    @Test
    void testContinueNext()
    {
        launch.openStorage((name, log, limit) -> store);
        final MapScene scene = start();
        iterate(5);
        startDeveloped(scene);
        launch.close();

        final MapScene again = start(open(store));
        iterate(5);
        assertFalse(getResort(again).lifts().isEmpty());
        assertEquals(Start.DEVELOPED, starts.get(starts.size() - 1));
    }

    /**
     * Test that the game is saved from time to time and when the application goes to the background.
     */
    @Test
    void testSave()
    {
        final MapScene scene = start(open(store));
        iterate(5);
        final byte[] first = read(AutoSave.KEY);
        placeLift(scene);
        assertArrayEquals(first, read(AutoSave.KEY));
        iterate((int) (AutoSave.PERIOD * 1.0E9 / FRAME_NANOS) + 2);
        final byte[] second = read(AutoSave.KEY);
        assertFalse(Arrays.equals(first, second));

        press(scene, Key.U);
        platform.post(PlatformEvent.Kind.BACKGROUND);
        iterate(1);
        assertFalse(Arrays.equals(second, read(AutoSave.KEY)));
    }

    /**
     * Test that a file that is not a saved game, or not one of this area, is kept aside and does not stop the game.
     */
    @Test
    void testRefused()
    {
        final byte[] newer = "{\"format\":\"game.save\",\"version\":99}".getBytes(StandardCharsets.UTF_8);
        final byte[] empty = "{\"format\":\"game.save\",\"version\":1}".getBytes(StandardCharsets.UTF_8);
        for (final byte[] data : List.of(newer, empty))
        {
            store.write(AutoSave.KEY, data);
            store.delete(AutoSave.REFUSED_KEY);
            final GameLaunch other = open(store);
            final MapScene scene = start(other);
            iterate(8);
            assertTrue(scene.isMapShown());
            assertTrue(getResort(scene).lifts().isEmpty());
            assertArrayEquals(data, read(AutoSave.REFUSED_KEY));
            other.close();
            assertFalse(Arrays.equals(data, read(AutoSave.KEY)));
        }
    }

    /**
     * Test that nothing is saved before the first map.
     */
    @Test
    void testNothingToSave()
    {
        final GameLaunch other = open(store);
        start(other);
        other.close();
        assertThrows(ResourceException.class, () -> read(AutoSave.KEY));
    }

    /**
     * Test that the game cannot be ended where an application never ends by itself.
     */
    @Test
    void testNoEnd()
    {
        final MapScene scene = new MapScene(launch.getContext(), new Workers(launch.getContext()), source, false);
        launch.start(context -> scene);
        platform.resize(WIDTH, HEIGHT);
        iterate(6);

        press(scene, Key.Q);
        press(scene, Key.Q);
        assertTrue(launch.getContext().getWiring().getLoop().isRunning());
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
        scene.getGuide().getGuide().toggle();
        iterate(5);
        assertFalse(scene.isMapShown());
        assertEquals(2, renderer.getLastFrame().size());

        press(scene, Key.N);
        assertTrue(scene.isMapShown());

        broken = MapScene.FIRST_SEED + 2;
        startNext(scene);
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
     * Test that the figures of the visitors are shown and hidden, and that a click close to a skier follows the party.
     */
    @Test
    void testVisitors()
    {
        final MapScene scene = start();
        scene.getGuide().getGuide().toggle();
        iterate(5);
        startDeveloped(scene);
        iterate(2);
        final int hidden = renderer.getLastFrame().size();
        press(scene, Key.V);
        final int shown = renderer.getLastFrame().size();
        assertNotEquals(hidden, shown, "The card takes the place of the sign to the next resort");
        press(scene, Key.V);
        assertEquals(hidden, renderer.getLastFrame().size());

        // The budget takes the place of the visitors, and the other way round.
        press(scene, Key.B);
        final int budget = renderer.getLastFrame().size();
        assertNotEquals(hidden, budget);
        press(scene, Key.V);
        assertEquals(shown, renderer.getLastFrame().size());
        press(scene, Key.B);
        assertEquals(budget, renderer.getLastFrame().size());
        press(scene, Key.B);
        assertEquals(hidden, renderer.getLastFrame().size());

        press(scene, Key.DIGIT_7);
        for (int i = 0; i < 100 && scene.getSeason().getVisitors().getSummary().getPeople() == 0; i++)
        {
            iterate(20);
            if (scene.getSeason().isPaused())
            {
                press(scene, Key.SPACE);
            }
        }
        press(scene, Key.DIGIT_5);
        iterate(100);
        assertTrue(renderer.getLastFrame().size() > hidden + 50, "Skiers are drawn");
        press(scene, Key.ESCAPE);
        launch.close();
    }

    /**
     * Test that the buttons of the rules and of the budget are shown, and do what they ask.
     */
    @Test
    void testManual()
    {
        final MapScene scene = start();
        scene.getGuide().getGuide().toggle();
        iterate(5);
        startDeveloped(scene);
        iterate(2);
        final int hidden = renderer.getLastFrame().size();
        press(scene, Key.A);
        final int rules = renderer.getLastFrame().size();
        assertTrue(rules > hidden);
        final Orders orders = scene.getSeason().getOperation().getOrders();
        final Budget budget = scene.getSeason().getBudget();
        final int fare = budget.getFare();
        final long cash = budget.getCash();
        for (int x = 0; x < WIDTH * 3 / 4; x += 8)
        {
            for (int y = 0; y < HEIGHT / 2; y += 8)
            {
                if (orders.isAutomatic(Automation.PRICE) && scene.getHud().find(x, y) == Command.PRICE)
                {
                    scene.getInput().setPointer(0, x, y, true);
                    press(scene, PointerButton.LEFT);
                }
            }
        }
        assertFalse(orders.isAutomatic(Automation.PRICE), "The box of the price is found");
        assertNotEquals(fare, budget.getFare());
        assertTrue(renderer.getLastFrame().size() > rules, "The price can be changed");
        assertEquals(cash, budget.getCash());

        // The pointer is no longer on what was behind the box.
        scene.getInput().setPointer(0, WIDTH / 2.0, HEIGHT / 2.0, true);
        press(scene, Key.B);
        assertNotEquals(rules, renderer.getLastFrame().size());
        press(scene, Key.A);
        press(scene, Key.A);
        assertEquals(hidden, renderer.getLastFrame().size());
        launch.close();
    }

    /**
     * Test that the commands of the rules and of the bank change the days, and that the others do not.
     */
    @Test
    void testManualControl()
    {
        final MapScene scene = start();
        iterate(5);
        startDeveloped(scene);
        iterate(2);
        final Planning planning = scene.getPlanning();
        final Season season = scene.getSeason();
        final Budget budget = season.getBudget();
        assertFalse(ManualControl.execute(Command.ROPE_TOW, planning, season));
        final long cash = budget.getCash();
        assertTrue(ManualControl.execute(Command.BORROW, planning, season));
        assertEquals(cash + budget.getLoan().getStep(), budget.getCash());
        assertTrue(ManualControl.execute(Command.REPAY, planning, season));
        assertEquals(cash, budget.getCash());
        ManualControl.execute(Command.PRICE, planning, season);
        final int fare = budget.getFare();
        ManualControl.execute(Command.DEARER, planning, season);
        assertTrue(budget.getFare() > fare);
        ManualControl.execute(Command.CHEAPER, planning, season);
        assertEquals(fare, budget.getFare());
        final Staff staff = season.getStaff();
        final int pay = staff.getPay();
        ManualControl.execute(Command.HIRING, planning, season);
        assertEquals(pay, staff.getPay());
        ManualControl.execute(Command.PAY_MORE, planning, season);
        assertTrue(staff.getPay() > pay);
        ManualControl.execute(Command.PAY_LESS, planning, season);
        assertEquals(pay, staff.getPay());
        assertTrue(ManualControl.execute(Command.ORDER_CLOSED, planning, season), "Nothing is selected");
        assertTrue(ManualControl.execute(Command.EVENT_ACT, planning, season), "Nothing happens");
        assertTrue(ManualControl.execute(Command.EVENT_LEAVE, planning, season), "Nothing happens");
        assertEquals(cash, budget.getCash());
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
        press(scene, Key.DIGIT_7);
        iterate(200);
        assertNotEquals(first, scene.getSeason().getDate());
        startNext(scene);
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
     * Test that each command has its key, but the types of lifts and the choices for snow cannons.
     */
    @Test
    void testControls()
    {
        final int[] keys =
        {
            Key.L, Key.R, Key.C, Key.G, Key.T, Key.F, Key.V, Key.B, Key.W, Key.P, Key.K, Key.E, Key.A, Key.M, Key.DELETE,
            Key.U, Key.N, Key.Q, Key.DIGIT_0, Key.DIGIT_1, Key.DIGIT_2, Key.DIGIT_3, Key.DIGIT_4, Key.I, Key.SPACE,
            Key.DIGIT_5, Key.DIGIT_6, Key.DIGIT_7, Key.DIGIT_8, Key.EQUAL, Key.MINUS, Key.PAGE_UP, Key.PAGE_DOWN, Key.X
        };
        final List<Command> commands = Arrays.stream(Command.values())
                                             .filter(command -> !command.isButtonOnly())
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

    /**
     * Test the wheel, the keys and the buttons of the zoom, and that a lift is placed at the same place of the ground
     * where the map is seen closer.
     */
    @Test
    void testZoom()
    {
        final MapScene scene = start();
        iterate(5);
        final MapCamera camera = scene.getViewer().getCamera();
        final MapView view = scene.getPlanning().getView();
        final GroundPoint town = getResort(scene).stations().get(0).getPoint();
        final GroundPoint top = new GroundPoint(town.x(), town.y() + 1500);
        final double x = view.getX(town);
        final double y = view.getY(town);
        scene.getInput().setPointer(0, x, y, true);
        press(scene, PointerButton.WHEEL_UP);
        press(scene, Key.EQUAL);
        iterate(60);
        assertEquals(2, camera.getLevel());
        assertEquals(x, camera.getPictureX(x), 1);

        press(scene, Key.L);
        click(scene, town);
        click(scene, top);
        click(scene, top);
        assertEquals(1, getResort(scene).lifts().size());
        final Station station = getResort(scene).stations().get(1);
        assertTrue(station.getPoint().getDistance(top) < 20, () -> "Distance " + station.getPoint().getDistance(top));

        press(scene, PointerButton.WHEEL_DOWN);
        press(scene, Key.MINUS);
        press(scene, Key.MINUS);
        iterate(60);
        assertEquals(0, camera.getLevel());
        launch.close();
    }

    /**
     * Test that the map follows the pointer and the arrow keys, and that a press that moves it is not a click.
     */
    @Test
    void testDrag()
    {
        final MapScene scene = start();
        scene.getGuide().getGuide().toggle();
        iterate(5);
        final MapCamera camera = scene.getViewer().getCamera();
        final InputState input = scene.getInput();
        press(scene, Key.EQUAL);
        press(scene, Key.EQUAL);
        iterate(60);
        press(scene, Key.L);
        final double left = camera.getLeft();
        input.setPointer(0, WIDTH / 2.0, HEIGHT / 2.0, true);
        input.press(PointerButton.LEFT);
        iterate(2);
        input.setPointer(0, WIDTH / 2.0 + 50, HEIGHT / 2.0, true);
        iterate(2);
        input.release(PointerButton.LEFT);
        iterate(2);
        assertEquals(left + 50, camera.getLeft());
        assertTrue(scene.getPlanning().getPoints().isEmpty());
        press(scene, PointerButton.LEFT);
        assertEquals(1, scene.getPlanning().getPoints().size());

        input.press(Key.RIGHT);
        iterate(10);
        input.release(Key.RIGHT);
        assertTrue(camera.getLeft() < left + 50);
        launch.close();
    }

    /**
     * Test that two fingers bring the map closer.
     */
    @Test
    void testPinch()
    {
        final MapScene scene = start();
        iterate(5);
        final InputState input = scene.getInput();
        input.setPointer(0, WIDTH / 2.0 - 50, HEIGHT / 2.0, true);
        input.setPointer(1, WIDTH / 2.0 + 50, HEIGHT / 2.0, true);
        iterate(2);
        input.setPointer(0, WIDTH / 2.0 - 100, HEIGHT / 2.0, true);
        input.setPointer(1, WIDTH / 2.0 + 100, HEIGHT / 2.0, true);
        iterate(2);
        final MapCamera camera = scene.getViewer().getCamera();
        assertEquals(2, camera.getCloseness(), 0.1);
        input.setPointer(0, 0, 0, false);
        input.setPointer(1, 0, 0, false);
        iterate(60);
        assertEquals(2, camera.getLevel());
        launch.close();
    }

    /**
     * Test that each key gives its speed to the time, which then runs.
     */
    @Test
    void testSpeeds()
    {
        final MapScene scene = start();
        iterate(5);
        final int[] keys =
        {
            Key.DIGIT_5, Key.DIGIT_6, Key.DIGIT_7, Key.DIGIT_8
        };
        assertEquals(Pace.COUNT, keys.length);
        for (int i = 0; i < keys.length; i++)
        {
            final double before = scene.getSeason().getTime();
            press(scene, keys[i]);
            assertEquals(i, scene.getSeason().getSpeed());
            assertFalse(scene.getSeason().isPaused());
            iterate(5);
            assertTrue(scene.getSeason().getTime() > before);
        }
        launch.close();
    }

    /**
     * Test that the map unfolds on a neighbor while the days go on, that nothing is placed there, and that a tool or the
     * other sign goes back to the resort of the player.
     */
    @Test
    void testUnfold()
    {
        final MapScene scene = start();
        iterate(5);
        final MapCamera camera = scene.getViewer().getCamera();
        final int side = TestArea.create(Start.EMPTY).getNeighbors().get(0).side();
        final int there = side < 0 ? Key.PAGE_UP : Key.PAGE_DOWN;
        final int home = side < 0 ? Key.PAGE_DOWN : Key.PAGE_UP;
        assertEquals(0, neighbors);
        press(scene, there);
        assertEquals(1, neighbors);
        iterate(150);
        assertTrue(scene.getViewer().isUnfolded(side));
        assertEquals(side, camera.getPanel());

        scene.getInput().setPointer(0, WIDTH / 2.0, HEIGHT / 3.0, true);
        press(scene, PointerButton.LEFT);
        assertEquals(side, camera.getPanel());
        press(scene, home);
        iterate(150);
        assertEquals(0, camera.getPanel());
        press(scene, there);
        iterate(150);
        assertEquals(side, camera.getPanel());
        press(scene, Key.L);
        iterate(150);
        assertEquals(0, camera.getPanel());

        press(scene, there);
        iterate(150);
        platform.resize(WIDTH + 100, HEIGHT);
        iterate(200);
        assertEquals(side, camera.getPanel(), "The same resort is shown at another size");
        assertEquals(1, neighbors, "It is created only once");
        assertTrue(getResort(scene).lifts().isEmpty());

        startNext(scene);
        iterate(20);
        assertFalse(scene.getViewer().isUnfolded(side));
        assertEquals(0, camera.getPanel());
        launch.close();
    }

    /**
     * Test that a neighbor that cannot be created leaves the resort as it is.
     */
    @Test
    void testUnfoldFailure()
    {
        final MapScene scene = start();
        iterate(5);
        lost = true;
        final int side = TestArea.create(Start.EMPTY).getNeighbors().get(0).side();
        press(scene, side < 0 ? Key.PAGE_UP : Key.PAGE_DOWN);
        iterate(5);
        assertFalse(scene.getViewer().isUnfolded(side));
        press(scene, Key.ENTER);
        press(scene, Key.L);
        press(scene, Key.L);
        assertEquals(0, scene.getViewer().getCamera().getPanel());
        assertTrue(scene.isMapShown());
        lost = false;
        press(scene, side < 0 ? Key.PAGE_UP : Key.PAGE_DOWN);
        iterate(150);
        assertTrue(scene.getViewer().isUnfolded(side));
        launch.close();
    }

    /**
     * Test that the map turns to the opposite valley and back, by the key and when the player takes a tool, and that it
     * stays there when the display changes.
     */
    @Test
    void testTurn()
    {
        final MapScene scene = start();
        iterate(5);
        final MapViewer viewer = scene.getViewer();
        press(scene, Key.X);
        assertEquals(1, neighbors);
        iterate(150);
        assertTrue(viewer.isTurned());
        assertEquals(Neighbor.OPPOSITE, viewer.getPanel());
        press(scene, Key.PAGE_UP);
        press(scene, Key.PAGE_DOWN);
        iterate(150);
        assertEquals(Neighbor.OPPOSITE, viewer.getPanel(), "Only the ridge leads out of the opposite valley");
        assertEquals(1, neighbors);

        platform.resize(WIDTH + 100, HEIGHT);
        iterate(200);
        assertTrue(scene.getViewer().isTurned(), "The same side is shown at another size");
        press(scene, Key.X);
        iterate(150);
        assertFalse(scene.getViewer().isTurned());
        assertEquals(0, scene.getViewer().getPanel());
        press(scene, Key.X);
        iterate(150);
        assertTrue(scene.getViewer().isTurned());
        press(scene, Key.L);
        iterate(150);
        assertFalse(scene.getViewer().isTurned(), "The player builds in the own resort");
        assertTrue(getResort(scene).lifts().isEmpty());
        assertEquals(1, neighbors, "It is created only once");
        launch.close();
    }

    /**
     * Press twice the button that buys the resort shown, under the lines of the panel.
     * 
     * @param scene The scene.
     */
    private void buy(MapScene scene)
    {
        final Season home = scene.getSeason();
        for (double y = 100; y < HEIGHT / 2.0 && scene.getSeason() == home; y += 15)
        {
            scene.getInput().setPointer(0, 60, y, true);
            press(scene, PointerButton.LEFT);
            press(scene, PointerButton.LEFT);
        }
    }

    /**
     * Test that the player opens a free mountain, where only a village is, and builds there.
     */
    @Test
    void testOpenArea()
    {
        free = true;
        final MapScene scene = start(open(store));
        iterate(5);
        final Season home = scene.getSeason();
        press(scene, Key.X);
        iterate(150);
        final long cash = home.getBudget().getCash();
        buy(scene);

        final Season opened = scene.getSeason();
        assertNotSame(home, opened, "Money: " + cash);
        assertEquals(cash - opened.getBudget().getPrice(), home.getBudget().getCash());
        assertTrue(getResort(scene).lifts().isEmpty());
        press(scene, Key.L);
        iterate(5);
        assertEquals(Tool.LIFT, scene.getPlanning().getTool());
        assertSame(opened, scene.getSeason(), "The player builds there");
    }

    /**
     * Test that a neighbor can be bought on the day the winter ends, when the player reads the report of a winter the
     * neighbor did not live.
     */
    @Test
    void testBuyAfterWinter()
    {
        final MapScene scene = start(open(store));
        iterate(5);
        startDeveloped(scene);
        iterate(20);
        final Season home = scene.getSeason();
        while (home.getNotice() != Notice.WINTER_ENDS)
        {
            home.setSpeed(2);
            while (!home.isPaused())
            {
                TestArea.pass(home);
            }
        }
        while (home.getBudget().getTreasury().canBorrow())
        {
            home.getBudget().getTreasury().borrow();
        }
        press(scene, Key.X);
        iterate(150);
        buy(scene);
        iterate(5);
        final Season bought = scene.getSeason();
        assertNotSame(home, bought, "Money: " + home.getBudget().getCash());
        assertEquals(Notice.WINTER_ENDS, bought.getNotice());
        assertNull(bought.getReport().getAccounts());
    }

    /**
     * Test that the player merges with the resort of the opposite valley once the first one is well known, then links both
     * and gives the link up.
     */
    @Test
    void testMerge()
    {
        final MapScene scene = start(open(store));
        iterate(5);
        startDeveloped(scene);
        iterate(20);
        final Season home = scene.getSeason();
        for (int i = 0; i < 20 && home.getVisitors().getFame() < 70; i++)
        {
            home.setSpeed(2);
            while (!home.isPaused())
            {
                TestArea.pass(home);
            }
        }
        final long cash = home.getBudget().getCash();
        press(scene, Key.X);
        iterate(150);
        for (double y = 100; y < HEIGHT / 2.0 && scene.getSeason() == home; y += 15)
        {
            // At the right of the button that buys it.
            scene.getInput().setPointer(0, 200, y, true);
            press(scene, PointerButton.LEFT);
            press(scene, PointerButton.LEFT);
        }
        final Season merged = scene.getSeason();
        assertNotSame(home, merged, "Reputation: " + home.getVisitors().getFame());
        assertEquals(cash, home.getBudget().getCash(), "Nothing is paid");

        while (home.getBudget().getTreasury().canBorrow())
        {
            home.getBudget().getTreasury().borrow();
        }
        merged.refresh();
        iterate(5);
        assertTrue(merged.getLink().isPossible());
        for (double y = 100; y < HEIGHT / 2.0 && !merged.getLink().isPlanned(); y += 15)
        {
            scene.getInput().setPointer(0, 60, y, true);
            press(scene, PointerButton.LEFT);
        }
        assertTrue(merged.getLink().isPlanned());
        iterate(5);
        merged.getLink().toggle();
        assertFalse(merged.getLink().isPlanned());
    }

    /**
     * Test that a neighbor is bought with the money of the first resort, that its town is alive, that the player then
     * builds there and in the first resort by turns, and that both are in the saved game.
     */
    @Test
    void testBuy()
    {
        launch.openStorage((name, log, limit) -> store);
        final MapScene scene = start();
        iterate(5);
        startDeveloped(scene);
        iterate(20);
        final int own = getResort(scene).lifts().size();
        final Season home = scene.getSeason();
        press(scene, Key.X);
        iterate(150);
        assertSame(home, scene.getSeason(), "It is not bought yet");
        while (home.getBudget().getTreasury().canBorrow())
        {
            home.getBudget().getTreasury().borrow();
        }
        final long cash = home.getBudget().getCash();
        buy(scene);
        final Season bought = scene.getSeason();
        assertNotSame(home, bought, "Money: " + cash);
        assertTrue(home.isOwned(bought));
        assertEquals(cash - bought.getBudget().getPrice(), bought.getBudget().getCash());

        press(scene, Key.T);
        iterate(20);
        assertSame(bought.getTownEditor(), scene.getPlaces().town().getPlanning().getTown());
        assertFalse(scene.getPlaces().town().getView().getLife().getVehicles().isEmpty(), "Its town is alive too");
        press(scene, Key.T);
        iterate(5);

        final int lifts = getResort(scene).lifts().size();
        assertTrue(lifts > 0);
        press(scene, Key.L);
        iterate(150);
        assertTrue(scene.getViewer().isTurned(), "The player builds there");
        assertEquals(Tool.LIFT, scene.getPlanning().getTool());
        press(scene, Key.X);
        iterate(150);
        assertSame(home, scene.getSeason());
        assertEquals(Tool.LIFT, scene.getPlanning().getTool(), "The tool stays in hand");
        assertEquals(own, getResort(scene).lifts().size());
        press(scene, Key.L);
        press(scene, Key.X);
        iterate(150);
        assertSame(bought, scene.getSeason());
        assertEquals(lifts, getResort(scene).lifts().size());
        platform.resize(WIDTH + 100, HEIGHT);
        iterate(200);
        assertSame(bought, scene.getSeason(), "The same resort is used at another size");
        launch.close();

        final MapScene again = start(open(store));
        iterate(5);
        assertEquals(own, getResort(again).lifts().size());
        final Season saved = again.getSeason();
        press(again, Key.X);
        iterate(150);
        assertNotSame(saved, again.getSeason(), "It is still a resort of the player");
        assertEquals(lifts, getResort(again).lifts().size());
        assertEquals(saved.getBudget().getCash(), again.getSeason().getBudget().getCash());
    }

    /**
     * Test that the snowpark is placed on the map, that its own view opens at once, that a feature is placed there and
     * saved, and that the sign on the map opens it again.
     */
    @Test
    void testPark()
    {
        launch.openStorage((name, log, limit) -> store);
        final MapScene scene = start();
        iterate(5);
        startDeveloped(scene);
        iterate(5);
        final ParkEditor park = scene.getSeason().getPark().getEditor();
        press(scene, Key.F);
        assertFalse(scene.getPlaces().park().isOpen());
        assertEquals(Tool.SNOWPARK, scene.getPlanning().getTool());
        click(scene, TestPark.find(park, getResort(scene), 0).getPlace());
        assertTrue(park.isPlaced());
        assertTrue(scene.getPlaces().park().isOpen());
        iterate(5);

        scene.getPlaces().park().getPlanning().choose(Feature.JUMP_SMALL);
        scene.getInput().setPointer(0, WIDTH / 2.0, HEIGHT / 2.0, true);
        press(scene, PointerButton.LEFT);
        assertEquals(1, park.getPlan().fixtures().size());
        assertTrue(park.getPlanned() > 0);
        press(scene, Key.ESCAPE);
        press(scene, Key.F);
        assertFalse(scene.getPlaces().park().isOpen());
        click(scene, park.getSign());
        assertTrue(scene.getPlaces().park().isOpen(), "Its sign opens it");
        press(scene, Key.T);
        assertFalse(scene.getPlaces().park().isOpen(), "One place at a time");
        press(scene, Key.F);
        assertFalse(scene.getPlaces().town().isOpen());

        park.undo();
        iterate(2);
        assertTrue(scene.getPlaces().park().isOpen());
        park.undo();
        iterate(2);
        assertFalse(scene.getPlaces().park().isOpen(), "There is no park any more");
        TestPark.fill(park, getResort(scene));
        launch.close();

        final MapScene again = start(open(store));
        iterate(5);
        assertEquals(park.getPlan(), again.getSeason().getPark().getEditor().getPlan());
    }

    /**
     * Press a place of the display.
     * 
     * @param scene The scene.
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     */
    private void click(MapScene scene, double x, double y)
    {
        scene.getInput().setPointer(0, x, y, true);
        press(scene, PointerButton.LEFT);
    }

    /**
     * Test that a click beside a page closes it and does nothing else, as the key that goes one step back, and that a
     * click is for the map while something is drawn.
     */
    @Test
    void testClickBeside()
    {
        final MapScene scene = start();
        scene.getGuide().getGuide().toggle();
        iterate(5);
        placeLift(scene);
        press(scene, Key.ESCAPE);
        press(scene, Key.ESCAPE);
        final GroundPoint town = getResort(scene).stations().get(0).getPoint();
        final GroundPoint middle = new GroundPoint(town.x(), town.y() + 750);
        for (final int key : new int[]
        {
            Key.B, Key.K, Key.A, Key.M, Key.V
        })
        {
            scene.getInput().setPointer(0, 0, 0, false);
            press(scene, key);
            final int opened = renderer.getLastFrame().size();
            assertEquals(key != Key.V, scene.getHud().hasPopup());
            if (key == Key.B || key == Key.K || key == Key.V)
            {
                // The card is over the lift.
                click(scene, WIDTH / 4.0, HEIGHT / 2.0);
            }
            else
            {
                click(scene, middle);
            }
            assertFalse(scene.getHud().hasPopup());
            assertNull(scene.getPlanning().getSelection(), "The click only closes the page");
            scene.getInput().setPointer(0, 0, 0, false);
            iterate(2);
            assertNotEquals(opened, renderer.getLastFrame().size());
            press(scene, key);
            press(scene, Key.ESCAPE);
            assertFalse(scene.getHud().hasPopup());
        }
        click(scene, middle);
        assertNotNull(scene.getPlanning().getSelection());
        launch.close();
    }

    /**
     * Test that a click beside a card closes it with a run selected, which stays, and that the next one is for the map.
     */
    @Test
    void testClickBesideSelected()
    {
        final MapScene scene = start();
        scene.getGuide().getGuide().toggle();
        iterate(5);
        placeLift(scene);
        press(scene, Key.ESCAPE);
        press(scene, Key.ESCAPE);
        final GroundPoint town = getResort(scene).stations().get(0).getPoint();
        press(scene, Key.R);
        click(scene, new GroundPoint(town.x(), town.y() + 1500));
        click(scene, town);
        assertEquals(1, getResort(scene).runs().size());
        press(scene, Key.ESCAPE);
        press(scene, Key.ESCAPE);
        final Path path = getResort(scene).runs().get(0).path();
        click(scene, path.getPoint(path.size() / 2));
        final Selection selection = scene.getPlanning().getSelection();
        assertNotNull(selection);
        assertFalse(selection.lift());

        // As the end of the game does.
        scene.getHud().askCard(Command.STAMPS);
        scene.getHud().showPageCard(scene.getSeason(), getResort(scene));
        assertTrue(scene.getHud().hasCard());
        click(scene, WIDTH / 4.0, HEIGHT / 2.0);
        assertFalse(scene.getHud().hasPopup());
        assertEquals(selection, scene.getPlanning().getSelection());

        click(scene, WIDTH / 4.0, HEIGHT / 2.0);
        assertNull(scene.getPlanning().getSelection());
        launch.close();
    }

    /**
     * Test that a click beside a card of the town closes it, and that the town is not clicked.
     */
    @Test
    void testClickBesideInTown()
    {
        final MapScene scene = start();
        iterate(5);
        press(scene, Key.T);
        final InnerHud hud = scene.getPlaces().town().getHud();
        for (final int key : new int[]
        {
            Key.B, Key.E, Key.M
        })
        {
            press(scene, key);
            assertTrue(hud.hasPopup());
            click(scene, WIDTH / 4.0, HEIGHT / 2.0);
            assertFalse(hud.hasPopup());
            assertNull(scene.getPlaces().town().getPlanning().getSelected());
            press(scene, key);
            press(scene, Key.ESCAPE);
            assertFalse(hud.hasPopup());
        }
        assertTrue(scene.getPlaces().town().isOpen());
        launch.close();
    }

    /**
     * Test that the tools are hidden with their button, in the town as well, and stay so the next time.
     */
    @Test
    void testFold()
    {
        launch.openStorage((name, log, limit) -> store);
        final MapScene scene = start();
        iterate(5);
        assertEquals(Command.LIFT, scene.getHud().find(WIDTH - 40, 20));
        double x = WIDTH - 40;
        while (scene.getHud().find(x, 20) != Command.FOLD_MENU)
        {
            x -= 1;
        }
        click(scene, x - 5, 20);
        assertNotEquals(Command.LIFT, scene.getHud().find(WIDTH - 40, 20));
        press(scene, Key.T);
        assertEquals(Command.FOLD_MENU, scene.getPlaces().town().getHud().find(WIDTH - 25, 20));
        launch.close();

        final MapScene again = start(open(store));
        iterate(5);
        assertEquals(Command.FOLD_MENU, again.getHud().find(WIDTH - 25, 20));
        click(again, WIDTH - 25, 20);
        assertEquals(Command.LIFT, again.getHud().find(WIDTH - 40, 20));
    }
}
