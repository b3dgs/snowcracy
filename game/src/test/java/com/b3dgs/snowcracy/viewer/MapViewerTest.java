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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.FakeWorkerPool;
import com.b3dgs.lionengine.composition.GameContext;
import com.b3dgs.lionengine.composition.GameLaunch;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderCommand;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.overlay.MapOverlay;
import com.b3dgs.snowcracy.painting.Look;
import com.b3dgs.snowcracy.strings.Strings;
import com.b3dgs.snowcracy.terrain.SnowDepths;
import com.b3dgs.snowcracy.terrain.SnowSamples;

/**
 * Test {@link MapViewer}.
 */
final class MapViewerTest
{
    /** The width of the display. */
    private static final int WIDTH = 1280;
    /** The height of the display. */
    private static final int HEIGHT = 720;
    /** The tiles kept more than those of the display. */
    private static final int SPARE = 144;
    /** The duration of a step, in seconds. */
    private static final double STEP = 1.0 / 60;

    /** The display. */
    private final HeadlessPlatform platform = new HeadlessPlatform(WIDTH, HEIGHT);
    /** The renderer. */
    private final RecordingBackend renderer = new RecordingBackend();
    /** What the launcher gives the game. */
    private final GameContext context = new GameLaunch(Game.createOptions(), platform, renderer, () -> 0L).getContext();
    /** The number of tiles painted. */
    private int paintings;
    /** The overlay. */
    private final MapOverlay overlay = new MapOverlay(Fonts.load(Game.createResources()),
                                                      Strings.load(Game.createResources(), Strings.REFERENCE));
    /** The area. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** Its view. */
    private final MapView view = TestArea.open(map, WIDTH, HEIGHT, () -> paintings++);
    /** The workers that paint. */
    private FakeWorkerPool pool;
    /** The viewer. */
    private MapViewer viewer;
    /** Its camera. */
    private MapCamera camera;

    /**
     * Create the test.
     */
    MapViewerTest()
    {
        super();
        open(3);
    }

    /**
     * Open the map with some workers.
     * 
     * @param workers The number of workers.
     */
    private void open(int workers)
    {
        pool = new FakeWorkerPool(workers);
        viewer = new MapViewer(context, new Workers(context, pool, SPARE));
        camera = viewer.getCamera();
        final PictureFrame frame = PictureFrame.of(WIDTH, HEIGHT);
        viewer.setFrame(WIDTH, HEIGHT);
        viewer.open(new Opening(view, map.getEditor().getResort(), new Look(SnowDepths.DEEP, 0), frame, overlay));
    }

    /**
     * Update several times, with what the workers do.
     * 
     * @param count The number of updates.
     */
    private void update(int count)
    {
        for (int i = 0; i < count; i++)
        {
            viewer.update(STEP);
            pool.runAll();
            context.getWiring().getInbox().deliverAll();
        }
    }

    /**
     * Get what is drawn.
     * 
     * @return The pictures.
     */
    private List<RenderCommand> draw()
    {
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 64);
        viewer.drawGround(commands);
        viewer.drawResort(commands);
        final List<RenderCommand> drawn = new ArrayList<>();
        for (int i = 0; i < commands.size(); i++)
        {
            final RenderCommand command = new RenderCommand();
            commands.read(i, command);
            assertTrue(renderer.isAlive(command.getTexture()));
            drawn.add(command);
        }
        return drawn;
    }

    /**
     * Test that the whole map is shown at once, without tiles of the ground.
     */
    @Test
    void testWhole()
    {
        open(1);
        assertTrue(viewer.isOpen());
        assertTrue(viewer.isSharp());
        update(5);
        assertEquals(0, viewer.getTiles());
        final List<RenderCommand> drawn = draw();
        assertEquals(WIDTH, drawn.get(0).getSourceWidth());
        assertTrue(drawn.size() > 4, "The runs, the lifts and the names are over it");
        viewer.close();
        assertFalse(viewer.isOpen());
    }

    /**
     * Test that the map is drawn larger until the tiles are painted, then with them only, pixel for pixel.
     */
    @Test
    void testCloser()
    {
        camera.zoom(4, 600, 400);
        update(8);
        assertFalse(viewer.isSharp());
        final RenderCommand first = draw().get(0);
        assertEquals(WIDTH, first.getSourceWidth());
        assertTrue(first.getScaleX() > 1);
        assertTrue(viewer.getTiles() > 0, "The tiles are painted while the map glides");

        update(100);
        assertTrue(viewer.isSharp());
        for (final RenderCommand command : draw())
        {
            assertEquals(TileArea.SIDE, command.getSourceWidth());
            assertEquals(1, command.getScaleX());
            assertEquals(Math.rint(command.getX()), command.getX());
        }
        viewer.close();
        assertEquals(0, viewer.getTiles());
    }

    /**
     * Test that what the next zooms show is painted ahead: the map is sharp as soon as it rests.
     */
    @Test
    void testAhead()
    {
        camera.look(900, 200);
        update(60);
        assertTrue(viewer.getTiles() > 0);
        assertEquals(WIDTH, draw().get(0).getSourceWidth());
        for (final int steps : new int[]
        {
            1, 1, 2, -1
        })
        {
            camera.zoom(steps, 900, 200);
            while (camera.isMoving())
            {
                viewer.update(STEP);
            }
            viewer.update(STEP);
            assertTrue(isGroundSharp(), () -> "Level " + camera.getLevel());
            pool.runAll();
            context.getWiring().getInbox().deliverAll();
            update(60);
        }
        viewer.close();
    }

    /**
     * Tell whether only the tiles of the closeness of the camera are drawn.
     * 
     * @return <code>true</code> if the first one is not enlarged.
     */
    private boolean isGroundSharp()
    {
        final RenderCommand first = draw().get(0);
        return first.getSourceWidth() == TileArea.SIDE && Double.compare(first.getScaleX(), 1) == 0;
    }

    /**
     * Test that a single worker, which shares its time with the game in a page, paints only what the display shows, once
     * the map rests.
     */
    @Test
    void testSingle()
    {
        open(1);
        camera.zoom(4, 600, 400);
        update(2);
        assertEquals(0, viewer.getTiles());
        update(200);
        assertTrue(viewer.isSharp());
        final int count = viewer.getTiles();
        update(100);
        assertEquals(count, viewer.getTiles());

        camera.zoom(-4, 0, 0);
        update(60);
        viewer.setLook(0, new Look(SnowSamples.even(20, 0), 0));
        update(3);
        assertEquals(0, viewer.getTiles(), "What shows an old snow is not kept");
        viewer.close();
    }

    /**
     * Test that what is painted ahead takes few of the workers, and waits for the pointer to stay still.
     */
    @Test
    void testQuiet()
    {
        open(6);
        for (int i = 0; i < 60; i++)
        {
            camera.look(600 + i, 400);
            viewer.update(STEP);
        }
        assertEquals(0, pool.getPendingCount());
        for (int i = 0; i < 60; i++)
        {
            viewer.update(STEP);
        }
        assertEquals(2, pool.getPendingCount());

        camera.zoom(4, 600, 400);
        for (int i = 0; i < 60; i++)
        {
            viewer.update(STEP);
        }
        assertEquals(6, pool.getPendingCount(), "All of them paint what the display misses");
        viewer.close();
    }

    /**
     * Test that the closenesses a quick turn of the wheel goes through are not painted.
     */
    @Test
    void testQuick()
    {
        for (int i = 0; i < 4; i++)
        {
            camera.zoom(1, 600, 400);
            update(4);
        }
        assertEquals(0, paintings);
        update(20);
        assertTrue(viewer.isSharp());
        viewer.close();
    }

    /**
     * Test that a tile painted ahead follows the snow, without being painted again.
     */
    @Test
    void testSnowAhead()
    {
        update(60);
        final int count = viewer.getTiles();
        final int painted = paintings;
        viewer.setLook(0, new Look(SnowSamples.even(20, 0), 0));
        update(100);
        assertEquals(count, viewer.getTiles());
        assertEquals(painted, paintings);
        final int done = pool.getCompletedCount();
        camera.zoom(1, WIDTH / 2.0, HEIGHT / 2.0);
        update(1);
        final int first = draw().get(1).getTexture();
        update(60);
        assertTrue(renderer.isAlive(first), "The snow of the tile was the one of today");
        assertTrue(pool.getCompletedCount() > done);
        viewer.close();
    }

    /**
     * Test the tiles kept with the memory of the device.
     */
    @Test
    void testSpare()
    {
        final long mega = 1024L * 1024L;
        assertEquals(8, Workers.getSpare(64 * mega));
        assertEquals(16, Workers.getSpare(256 * mega));
        assertEquals(144, Workers.getSpare(8192 * mega));
        assertTrue(new Workers(context, new FakeWorkerPool(1), SPARE).isSingle());
        assertFalse(new Workers(context).isSingle());
    }

    /**
     * Test that the tiles seen before are still there, but not all of them.
     */
    @Test
    void testCache()
    {
        camera.zoom(6, 0, 0);
        update(100);
        final int count = viewer.getTiles();
        camera.drag(-TileArea.SIDE, 0);
        update(1);
        camera.drag(TileArea.SIDE, 0);
        update(1);
        assertTrue(viewer.isSharp(), "Nothing is painted again");

        for (int i = 0; i < 12; i++)
        {
            camera.drag(-2 * TileArea.SIDE, 0);
            update(40);
            assertTrue(viewer.isSharp());
        }
        assertTrue(viewer.getTiles() > count);
        assertTrue(viewer.getTiles() < count + 160, () -> viewer.getTiles() + " tiles");
        viewer.close();
    }

    /**
     * Test that another snow changes the pictures of the display, all in the same step.
     */
    @Test
    void testSnow()
    {
        camera.zoom(4, 600, 400);
        update(100);
        final int first = draw().get(0).getTexture();
        viewer.setLook(0, new Look(SnowSamples.even(20, 0), 0));
        update(3);
        assertFalse(renderer.isAlive(first));
        assertTrue(viewer.isSharp());
        final int second = draw().get(0).getTexture();
        assertNotEquals(first, second);
        viewer.setLook(0, new Look(SnowSamples.even(20.5, 0.01), 0));
        update(3);
        assertEquals(second, draw().get(0).getTexture(), "This is the same snow for the eye");
        viewer.close();
    }

    /**
     * Test that a town that grows changes the pictures of the display, all in the same step and without painting the
     * mountain again.
     */
    @Test
    void testTown()
    {
        camera.zoom(4, 600, 400);
        update(100);
        final int painted = paintings;
        final int first = draw().get(0).getTexture();
        viewer.setLook(0, new Look(SnowDepths.DEEP, 0));
        update(3);
        assertEquals(first, draw().get(0).getTexture(), "The town is the same");
        viewer.setLook(0, new Look(SnowDepths.DEEP, 2000));
        update(3);
        assertFalse(renderer.isAlive(first));
        assertTrue(viewer.isSharp());
        assertEquals(painted, paintings);
        viewer.close();
    }

    /**
     * Test that another resort changes what is over the ground, and not the ground.
     */
    @Test
    void testResort()
    {
        update(1);
        final List<RenderCommand> before = draw();
        final int ground = before.get(0).getTexture();
        final int over = before.get(before.size() - 1).getTexture();
        viewer.setResort(0, TestArea.create(Start.EMPTY).getEditor().getResort());
        update(3);
        assertEquals(ground, draw().get(0).getTexture());
        assertFalse(renderer.isAlive(over));
        viewer.close();
    }

    /**
     * Test that a panel unfolds beside the first one, is drawn only where it is seen, and folds with another map.
     */
    @Test
    void testUnfold()
    {
        update(1);
        final int alone = draw().size();
        final PictureFrame frame = PictureFrame.of(WIDTH, HEIGHT);
        assertFalse(viewer.isUnfolded(1));
        final Look other = new Look(SnowDepths.DEEP, 2000);
        viewer.unfold(1, new Opening(view, map.getEditor().getResort(), other, frame, overlay.fade()));
        assertTrue(viewer.isUnfolded(1));
        assertFalse(viewer.isUnfolded(-1));
        update(1);
        assertEquals(alone, draw().size());

        camera.drag(-WIDTH / 2.0, 0);
        update(3);
        assertTrue(draw().size() > alone);
        assertEquals(WIDTH / 2.0, viewer.getCamera(1).getLeft());
        assertEquals(1, camera.getPanel());
        camera.zoom(3, WIDTH / 2.0, HEIGHT / 2.0);
        update(60);
        assertTrue(viewer.isSharp());
        viewer.setLook(0, new Look(SnowSamples.even(20, 0), 0));
        update(3);
        assertTrue(viewer.isSharp());

        viewer.open(new Opening(view, map.getEditor().getResort(), new Look(SnowDepths.DEEP, 0), frame, overlay));
        assertFalse(viewer.isUnfolded(1));
        update(1);
        assertEquals(0, camera.getPanel());
        viewer.close();
    }
}
