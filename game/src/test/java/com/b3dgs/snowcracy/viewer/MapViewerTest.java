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
    /** The duration of a step, in seconds. */
    private static final double STEP = 1.0 / 60;

    /** The display. */
    private final HeadlessPlatform platform = new HeadlessPlatform(WIDTH, HEIGHT);
    /** The renderer. */
    private final RecordingBackend renderer = new RecordingBackend();
    /** What the launcher gives the game. */
    private final GameContext context = new GameLaunch(Game.createOptions(), platform, renderer, () -> 0L).getContext();
    /** The overlay. */
    private final MapOverlay overlay = new MapOverlay(Fonts.load(Game.createResources()),
                                                      Strings.load(Game.createResources(), Strings.REFERENCE));
    /** The area. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** Its view. */
    private final MapView view = TestArea.open(map, WIDTH, HEIGHT);
    /** The viewer. */
    private final MapViewer viewer = new MapViewer(context, new Workers(context), overlay);
    /** Its camera. */
    private final MapCamera camera = viewer.getCamera();

    /**
     * Create the test.
     */
    MapViewerTest()
    {
        super();
        final PictureFrame frame = PictureFrame.of(WIDTH, HEIGHT);
        camera.setFrame(frame, WIDTH, HEIGHT);
        viewer.open(new Opening(view, map.getEditor().getResort(), SnowDepths.DEEP, frame, overlay));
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
            platform.getWorkerPool().runAll();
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
        viewer.draw(commands);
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
        update(2);
        assertFalse(viewer.isSharp());
        final RenderCommand first = draw().get(0);
        assertEquals(WIDTH, first.getSourceWidth());
        assertTrue(first.getScaleX() > 1);
        assertEquals(0, viewer.getTiles(), "Nothing is painted before the map rests");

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
        assertTrue(viewer.getTiles() < count + 40, () -> viewer.getTiles() + " tiles");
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
        viewer.setSnow(SnowSamples.even(20, 0));
        update(3);
        assertFalse(renderer.isAlive(first));
        assertTrue(viewer.isSharp());
        final int second = draw().get(0).getTexture();
        assertNotEquals(first, second);
        viewer.setSnow(SnowSamples.even(20.5, 0.01));
        update(3);
        assertEquals(second, draw().get(0).getTexture(), "This is the same snow for the eye");

        camera.zoom(-4, 0, 0);
        update(60);
        viewer.setSnow(SnowDepths.DEEP);
        update(3);
        assertEquals(0, viewer.getTiles(), "What shows an old snow is not kept");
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
        viewer.setResort(TestArea.create(Start.EMPTY).getEditor().getResort());
        update(3);
        assertEquals(ground, draw().get(0).getTexture());
        assertFalse(renderer.isAlive(over));
        viewer.close();
    }
}
