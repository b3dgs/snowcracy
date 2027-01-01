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
package com.b3dgs.snowcracy.parkview;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.composition.GameContext;
import com.b3dgs.lionengine.composition.GameLaunch;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.daylight.Light;
import com.b3dgs.snowcracy.isometric.Atlas;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.snowpark.Feature;
import com.b3dgs.snowcracy.snowpark.Fixture;
import com.b3dgs.snowcracy.snowpark.ParkDay;
import com.b3dgs.snowcracy.snowpark.ParkEditor;
import com.b3dgs.snowcracy.snowpark.ParkPlan;
import com.b3dgs.snowcracy.snowpark.ParkPlanning;
import com.b3dgs.snowcracy.snowpark.TestPark;
import com.b3dgs.snowcracy.town.Cell;
import com.b3dgs.snowcracy.townlife.Moment;
import com.b3dgs.snowcracy.viewer.Workers;

/**
 * Test how the snowpark is drawn.
 */
final class ParkViewTest
{
    /** The width of the frame. */
    private static final int WIDTH = 1280;
    /** The height of the frame. */
    private static final int HEIGHT = 800;
    /** Snow for all the features, in centimeters. */
    private static final double DEEP = 200;

    /** The display. */
    private final HeadlessPlatform platform = new HeadlessPlatform(WIDTH, HEIGHT);
    /** The renderer. */
    private final RecordingBackend renderer = new RecordingBackend();
    /** What the launcher gives the game. */
    private final GameContext context = new GameLaunch(Game.createOptions(), platform, renderer, () -> 0L).getContext();
    /** The area. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** Its days. */
    private final Season season = TestArea.createSeason(map, true);
    /** The snowpark. */
    private final ParkEditor park = TestPark.create(map.getEditor().getResort());
    /** What the player does. */
    private final ParkPlanning planning = new ParkPlanning(park);
    /** The view. */
    private final ParkView view = new ParkView(Game.createResources(),
                                               renderer.getTextureStore(),
                                               new Workers(context));

    /**
     * Create the test.
     */
    ParkViewTest()
    {
        super();
        view.getCamera().setFrame(WIDTH, HEIGHT);
    }

    /**
     * Show a day once the pictures are made.
     * 
     * @param day The day.
     */
    private void show(ParkDay day)
    {
        view.update(park, day, new Light());
        platform.getWorkerPool().runAll();
        context.getWiring().getInbox().deliverAll();
        view.update(park, day, new Light());
    }

    /**
     * Get what is drawn.
     * 
     * @return The number of pictures.
     */
    private int draw()
    {
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 8192);
        view.draw(commands, new Shapes(renderer.getTextureStore()), planning);
        return commands.size();
    }

    /**
     * Test that the pictures are made aside, again for another zoom, and that what follows the pointer and what rides is
     * drawn over the park.
     */
    @Test
    void testDraw()
    {
        final ParkDay day = new ParkDay(park, true, DEEP, 0);
        day.setRiders(500);
        view.update(park, day, new Light());
        assertFalse(view.isReady());
        assertEquals(0, draw());
        show(day);
        assertTrue(view.isReady());
        final int empty = draw();
        assertTrue(empty > 0);

        view.getLife().look();
        view.getLife().update(day, park.getPlan(), new Moment(), season.getVisitors(), 0);
        final int full = draw();
        assertTrue(full >= empty + view.getLife().getCount());

        planning.choose(Feature.BOX);
        planning.move(33, 8);
        assertTrue(draw() > full);
        planning.cancel();
        planning.move(9, 7);
        planning.click();
        assertTrue(draw() > full);
        planning.cancel();

        show(new ParkDay(park, true, 0, 0));
        assertTrue(draw() > 0);

        final int cell = view.getCamera().getCell();
        view.getCamera().zoom(1, 0, 0);
        show(day);
        assertTrue(view.getCamera().getCell() > cell);
        view.close();
    }

    /**
     * Test that the whole park is in the first view, and that each cell is found under the pointer.
     */
    @Test
    void testCamera()
    {
        final ParkCamera camera = view.getCamera();
        camera.setCell(camera.getWanted());
        for (int i = 0; i < ParkPlan.COLUMNS * ParkPlan.ROWS; i++)
        {
            final int tx = i % ParkPlan.COLUMNS;
            final int ty = i / ParkPlan.COLUMNS;
            final double x = camera.getColumn((tx + 0.5) * ParkPlan.CELL, (ty + 0.5) * ParkPlan.CELL);
            final double y = camera.getLine((tx + 0.5) * ParkPlan.CELL, (ty + 0.5) * ParkPlan.CELL, 0);
            assertTrue(x > 0 && x < WIDTH && y > 0 && y < HEIGHT, tx + " " + ty);
            assertEquals(new Cell(tx, ty), camera.getCell(x, y));
        }
        assertNull(camera.getCell(0, HEIGHT / 2.0));
        assertTrue(camera.getLine(0, 0, 1) < camera.getLine(0, 0, 0));
    }

    /**
     * Test that all the pictures are in one sheet of a size that any device takes, with more snow on them in winter.
     */
    @Test
    void testSheet()
    {
        final ParkPictures pictures = new ParkPictures(Game.createResources(), Pause.NONE);
        final ParkSheet bare = new ParkSheet(pictures, ParkCamera.FULL, 0, Pause.NONE);
        final ParkSheet snowy = new ParkSheet(pictures, ParkCamera.FULL, ParkSheet.SNOWS, Pause.NONE);
        final Atlas atlas = snowy.getAtlas();
        assertTrue(atlas.getWidth() <= 4096 && atlas.getHeight() <= 4096, () -> atlas.getHeight() + " lines");
        for (final Decor thing : Decor.values())
        {
            final Atlas.Region place = snowy.get(thing);
            assertEquals(bare.get(thing), place);
            assertTrue(place.x() + place.width() <= atlas.getWidth() && place.y() + place.height() <= atlas.getHeight());
        }
        final Atlas.Region ground = snowy.getGround(0);
        final int middle = (ground.y() + ground.height() / 2) * atlas.getWidth() + ground.x() + ground.width() / 2;
        assertNotEquals(bare.getAtlas().getPixels()[middle], atlas.getPixels()[middle]);
    }

    /**
     * Test that what is behind is drawn first.
     */
    @Test
    void testOrder()
    {
        park.add(new Fixture(Feature.BOX, 33, 8));
        int last = Integer.MIN_VALUE;
        int planned = 0;
        for (final ParkScenery.Item item : new ParkScenery(park).getItems())
        {
            assertTrue(item.depth() >= last);
            last = item.depth();
            planned += item.planned() ? 1 : 0;
        }
        assertEquals(Feature.BOX.getColumns() + Feature.BOX.getRows(), planned);
    }
}
