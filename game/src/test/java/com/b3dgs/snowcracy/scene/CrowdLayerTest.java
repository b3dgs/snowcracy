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

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.calendar.Rhythm;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.viewer.MapCamera;
import com.b3dgs.snowcracy.viewer.PictureFrame;

/**
 * Test {@link CrowdLayer}.
 */
final class CrowdLayerTest
{
    /** The width of the display. */
    private static final int WIDTH = 1280;
    /** The height of the display. */
    private static final int HEIGHT = 720;
    /** The duration of a step, in seconds. */
    private static final double STEP = 0.2;
    /** The most cars of a night. */
    private static final int CARS = 6;

    /** The renderer. */
    private final RecordingBackend renderer = new RecordingBackend();

    /**
     * Create the test.
     */
    CrowdLayerTest()
    {
        super();
    }

    /**
     * Count what is drawn by a new layer, as when a saved game is continued.
     * 
     * @param season The days.
     * @param view The view of the area.
     * @return The number of draws.
     */
    private int count(Season season, MapView view)
    {
        final CrowdLayer layer = new CrowdLayer(new Estate(), Game.createResources(), renderer.getTextureStore());
        final Shapes shapes = new Shapes(renderer.getTextureStore());
        final MapCamera camera = new MapCamera();
        camera.setFrame(PictureFrame.of(WIDTH, HEIGHT), WIDTH, HEIGHT);
        layer.show(season, view, false);
        for (int i = 0; i < 10; i++)
        {
            layer.update(STEP);
        }
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 64);
        layer.draw(commands, shapes, camera);
        final int size = commands.size();
        shapes.close();
        layer.close();
        return size;
    }

    /**
     * Test that nobody stands in the town when a game goes on in the middle of the night.
     */
    @Test
    void testNight()
    {
        final PisteMap map = TestArea.create(Start.DEVELOPED);
        final MapView view = TestArea.open(map, WIDTH, HEIGHT);
        final Season season = TestArea.createSeason(map, true);
        while (season.getVisitors().getSummary().getPeople() == 0)
        {
            season.setSpeed(2);
            season.update(STEP, false);
        }
        season.setRhythm(Rhythm.DAY);
        season.setSpeed(3);
        while (season.isNight())
        {
            season.update(STEP, false);
        }
        final int day = count(season, view);
        while (!season.isNight())
        {
            season.update(STEP, false);
        }
        season.togglePause();
        assertTrue(count(season, view) <= CARS, "Only a car now and then");
        assertTrue(day > CARS);
    }
}
