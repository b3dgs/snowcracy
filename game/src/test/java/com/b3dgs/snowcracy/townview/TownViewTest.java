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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
import com.b3dgs.snowcracy.isometric.Bitmap;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.town.StructureType;
import com.b3dgs.snowcracy.town.TownEditor;
import com.b3dgs.snowcracy.town.TownPlanning;
import com.b3dgs.snowcracy.town.TownRules;
import com.b3dgs.snowcracy.townlife.Moment;
import com.b3dgs.snowcracy.townlife.TownLife;
import com.b3dgs.snowcracy.viewer.Workers;

/**
 * Test how the town is drawn.
 */
final class TownViewTest
{
    /** The display. */
    private final HeadlessPlatform platform = new HeadlessPlatform(1280, 720);
    /** The renderer. */
    private final RecordingBackend renderer = new RecordingBackend();
    /** What the launcher gives the game. */
    private final GameContext context = new GameLaunch(Game.createOptions(), platform, renderer, () -> 0L).getContext();
    /** The town. */
    private final TownEditor town = new TownEditor(38, TownRules.load(Game.createResources()), 1);

    /**
     * Create the test.
     */
    TownViewTest()
    {
        super();
    }

    /**
     * Finish the works under way.
     */
    private void finish()
    {
        platform.getWorkerPool().runAll();
        context.getWiring().getInbox().deliverAll();
    }

    /**
     * Test that the pictures are made aside, and again for another zoom or another snow, the ones before still shown.
     */
    @Test
    void testUpdate()
    {
        final TownView view = new TownView(Game.createResources(),
                                           renderer.getTextureStore(),
                                           new Workers(context));
        final Light light = new Light();
        view.getCamera().setFrame(1280, 720);
        view.update(town, 0, light);
        assertFalse(view.isReady());
        finish();
        assertTrue(view.isReady());
        view.update(town, 0, light);
        final int cell = view.getCamera().getCell();
        assertEquals(view.getCamera().getWanted(), cell);

        view.getCamera().zoom(1, 0, 0);
        view.update(town, 1, light);
        assertTrue(view.isReady());
        assertEquals(cell, view.getCamera().getCell());
        finish();
        assertTrue(view.getCamera().getCell() > cell);
        view.close();
    }

    /**
     * Test that the parts of a building are drawn from the back to the front, with all what stands between them.
     */
    @Test
    void testOrder()
    {
        final Map<List<Integer>, Integer> parts = new HashMap<>();
        int last = Integer.MIN_VALUE;
        for (final TownScenery.Item item : new TownScenery(town).getItems())
        {
            if (item.strip() != TownScenery.WHOLE)
            {
                final StructureType type = StructureType.values()[item.thing()];
                // Which half cell of the building it is, from its left corner.
                assertTrue(item.strip() < type.getWidth() + type.getHeight());
                parts.merge(List.of(Integer.valueOf(item.thing())), Integer.valueOf(1), Integer::sum);
            }
            last = Math.max(last, item.down());
        }
        assertTrue(last > 0);
        for (final StructureType type : StructureType.values())
        {
            final long count = town.getPlan().getStructures().stream().filter(other -> other.type() == type).count();
            assertEquals(count * (type.getWidth() + type.getHeight()),
                         parts.getOrDefault(List.of(Integer.valueOf(type.ordinal())), Integer.valueOf(0)).intValue(),
                         type.name());
        }
    }

    /**
     * Test that each building has its pictures, all in the sheet, whole and apart, with more snow on them in winter.
     */
    @Test
    void testSheet()
    {
        final TownPictures pictures = new TownPictures(Game.createResources(), Pause.NONE);
        final TownSheet summer = new TownSheet(pictures, 60, 0, Pause.NONE);
        final TownSheet winter = new TownSheet(pictures, 60, TownSheet.SNOWS, Pause.NONE);
        assertEquals(summer.getAtlas().getWidth(), winter.getAtlas().getWidth());
        for (final StructureType type : StructureType.values())
        {
            final Atlas.Region place = summer.getThing(type.ordinal());
            assertEquals((type.getWidth() + type.getHeight()) * 30, place.width(), type.name());
            assertTrue(place.x() >= 0 && place.x() + place.width() <= summer.getAtlas().getWidth());
            assertTrue(place.y() >= 0 && place.y() + place.height() <= summer.getAtlas().getHeight());
            assertEquals(place, winter.getThing(type.ordinal()));
            assertNotEquals(getSum(summer, place), getSum(winter, place), type.name());
        }
    }

    /**
     * Add the light of the colors of a picture.
     * 
     * @param sheet The pictures.
     * @param place The place of the picture.
     * @return The sum.
     */
    private static long getSum(TownSheet sheet, Atlas.Region place)
    {
        long sum = 0;
        for (int i = 0; i < place.width() * place.height(); i++)
        {
            final int color = sheet.getAtlas().getPixels()[(place.y() + i / place.width()) * sheet.getAtlas().getWidth()
                                                + place.x()
                                                + i % place.width()];
            sum += (color >> 16 & 0xFF) + (color >> 8 & 0xFF) + (color & 0xFF);
        }
        return sum;
    }

    /**
     * Open the town.
     * 
     * @return The view, with its pictures.
     */
    private TownView open()
    {
        final TownView view = new TownView(Game.createResources(), renderer.getTextureStore(), new Workers(context));
        view.getCamera().setFrame(1280, 720);
        view.update(town, 0, new Light());
        finish();
        view.update(town, 0, new Light());
        return view;
    }

    /**
     * Get what is drawn.
     * 
     * @param view The view.
     * @return The number of pictures.
     */
    private int draw(TownView view)
    {
        final CommandBuffer commands = new CommandBuffer(1280, 720, 4096);
        view.draw(commands, new Shapes(renderer.getTextureStore()), new TownPlanning(town));
        return commands.size();
    }

    /**
     * Test that who goes through the streets is drawn with the town.
     */
    @Test
    void testLife()
    {
        final TownView view = open();
        final int empty = draw(view);
        view.getLife().update(town, view.getMoment(), 1);
        final int count = view.getLife().getWalkers().size() + view.getLife().getVehicles().size();
        assertTrue(count > 0);
        assertTrue(draw(view) > empty);
        view.close();
    }

    /**
     * Test that those who are alive are sorted from the farthest to the nearest, with a picture for each of them.
     */
    @Test
    void testStage()
    {
        final TownLife life = new TownLife();
        final Moment moment = new Moment();
        life.update(town, moment, 1);
        final LifeStage stage = new LifeStage();
        stage.collect(town, life, moment);
        assertTrue(stage.getCount() > life.getWalkers().size() + life.getVehicles().size());
        for (int i = 0; i < stage.getCount(); i++)
        {
            final Figure figure = stage.get(i);
            assertTrue(figure.getFrame() >= 0 && figure.getFrame() < LifePictures.BEAMS);
            assertTrue(i == 0 || !stage.get(i - 1).isAfter(figure));
        }
    }

    /**
     * Test the pictures of what lives there: all of them are in the sheet, larger on a closer view, and the sheet can
     * be a texture of any device.
     */
    @Test
    void testFrames()
    {
        final TownPictures pictures = new TownPictures(Game.createResources(), Pause.NONE);
        final TownSheet far = new TownSheet(pictures, 60, 0, Pause.NONE);
        final TownSheet near = new TownSheet(pictures, TownCamera.FULL, 0, Pause.NONE);
        assertTrue(near.getAtlas().getWidth() <= 4096 && near.getAtlas().getHeight() <= 4096, () -> near.getAtlas().getHeight() + " lines");
        for (int i = 0; i < LifePictures.COUNT; i++)
        {
            final Atlas.Region place = near.getFrame(i);
            assertTrue(place.x() + place.width() <= near.getAtlas().getWidth() && place.y() + place.height() <= near.getAtlas().getHeight());
            assertTrue(far.getFrame(i).width() <= place.width());
        }
        // Somebody stands on the ground.
        assertTrue(near.getTop(LifePictures.PEOPLE) < -10);
        assertEquals(35 * 16, LifePictures.BEAMS - LifePictures.PEOPLE);
    }

    /**
     * Test that the houses go dark one after the other in the night, and the lamps of the streets do not.
     */
    @Test
    void testLamps()
    {
        final LifePainter painter = new LifePainter(new TownCamera());
        painter.start(town, -1, 1);
        double houses = 0;
        double lamps = 0;
        int count = 0;
        for (final TownScenery.Item item : new TownScenery(town).getItems())
        {
            if (item.thing() == StructureType.CHALETS.ordinal())
            {
                houses += painter.getLamps(item);
                count++;
            }
            else if (item.thing() >= TownPictures.getLamp(false))
            {
                lamps += painter.getLamps(item);
            }
        }
        assertEquals(count, houses, 0.001);
        assertTrue(lamps > 5, "There are lamps in the streets");
    }

    /**
     * Test that a smaller picture keeps the mean color of the visible points only.
     */
    @Test
    void testResize()
    {
        final Bitmap picture = new Bitmap(2, 0xFF204060, 0x00FFFFFF, 0xFF204060, 0x00FFFFFF);
        assertEquals(0x80204060, picture.resize(1, 1, Pause.NONE).getPixels()[0]);
        final Bitmap black = new Bitmap(1, 0xFF000000);
        final Bitmap white = new Bitmap(1, 0xFFFFFFFF);
        assertEquals(0xFF000000, black.mix(white, 0, Pause.NONE).getPixels()[0]);
        assertEquals(0xFFFFFFFF, black.mix(white, 1, Pause.NONE).getPixels()[0]);
        assertEquals(0xFF808080, black.mix(white, 0.5, Pause.NONE).getPixels()[0]);
    }
}
