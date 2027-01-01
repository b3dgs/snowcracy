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
package com.b3dgs.snowcracy.eveningview;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.audio.Effect;
import com.b3dgs.snowcracy.calendar.Rhythm;
import com.b3dgs.snowcracy.crowd.PictureFiles;
import com.b3dgs.snowcracy.evening.Act;
import com.b3dgs.snowcracy.evening.Descent;
import com.b3dgs.snowcracy.evening.Outlook;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.viewer.MapCamera;
import com.b3dgs.snowcracy.viewer.PictureFrame;

/**
 * Test the torches and the fireworks.
 */
final class EveningEffectsTest
{
    /** The width of the display. */
    private static final int WIDTH = 1280;
    /** The height of the display. */
    private static final int HEIGHT = 720;
    /** The duration of a step, in seconds. */
    private static final double STEP = 1.0 / 30;

    /** The renderer. */
    private final RecordingBackend renderer = new RecordingBackend();
    /** The files of the pictures. */
    private final PictureFiles files = new PictureFiles(Game.createResources(), EveningEffects.FILES, Pause.NONE);
    /** The shapes. */
    private final Shapes shapes = new Shapes(renderer.getTextureStore());
    /** The sounds played. */
    private final List<Effect> sounds = new ArrayList<>();
    /** How the map is seen. */
    private final MapCamera camera = new MapCamera();

    /**
     * Create the test.
     */
    EveningEffectsTest()
    {
        super();
        camera.setFrame(PictureFrame.of(WIDTH, HEIGHT), WIDTH, HEIGHT);
    }

    /**
     * Count what is drawn.
     * 
     * @param effects The effects.
     * @param streets Whether the town is seen.
     * @return The number of draws.
     */
    private int draw(EveningEffects effects, boolean streets)
    {
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 8192);
        if (streets)
        {
            effects.drawTown(commands, shapes);
        }
        else
        {
            effects.draw(commands, shapes, camera);
        }
        return commands.size();
    }

    /**
     * Test a whole evening: nothing before, the torches, the fireworks over them, then nothing again, with the sounds of
     * each. The game does not change.
     */
    @Test
    void testEvening()
    {
        final PisteMap map = TestArea.create(Start.DEVELOPED);
        final MapView view = TestArea.open(map, WIDTH, HEIGHT);
        final Season season = TestArea.createSeason(map, true);
        season.setSpeed(2);
        while (season.getEvening().getOutlook() != Outlook.PLANNED)
        {
            season.setSpeed(2);
            season.update(0.1, false);
        }
        season.setRhythm(Rhythm.DAY);
        season.setSpeed(2);
        final EveningEffects effects = new EveningEffects(renderer, files, sounds::add);
        assertEquals(0, draw(effects, false), "No area yet");
        effects.update(STEP, false);
        effects.show(season, view);
        effects.update(STEP, false);
        assertEquals(0, draw(effects, false));

        final Set<Act> seen = EnumSet.noneOf(Act.class);
        int most = 0;
        for (int i = 0; seen.size() < 2 || season.getEvening().getAct() != null; i++)
        {
            season.getEvening().watch(Act.DESCENT);
            season.update(STEP, false);
            effects.update(STEP, false);
            if (season.getEvening().getAct() != null && seen.add(season.getEvening().getAct()))
            {
                effects.show(season, view);
            }
            if (i % 30 == 0 && season.getEvening().getAct() == Act.FIREWORKS)
            {
                most = Math.max(most, draw(effects, false));
            }
            else if (i % 30 == 0 && seen.contains(Act.DESCENT))
            {
                assertFalse(sounds.contains(Effect.ROCKET));
            }
        }
        assertTrue(most > 200, "Many sparks");
        assertTrue(sounds.containsAll(List.of(Effect.ROCKET, Effect.BURST, Effect.CRACKLE, Effect.CHEERS)));
        for (int i = 0; i < 300; i++)
        {
            effects.update(STEP, false);
        }
        assertEquals(0, draw(effects, false), "All goes out");
        assertEquals(0, draw(effects, true));
        effects.close();
    }

    /**
     * Test that the torches come down one after the other, and that all are at the bottom at the end.
     */
    @Test
    void testTorches()
    {
        final PisteMap map = TestArea.create(Start.DEVELOPED);
        final MapView view = TestArea.open(map, WIDTH, HEIGHT);
        final GroundPoint town = map.getEditor().getResort().stations().get(0).getPoint();
        final Descent way = new Descent(List.of(new GroundPoint(town.x(), town.y() + 1500),
                                                new GroundPoint(town.x() + 200, town.y() + 700),
                                                town));
        final EveningPictures pictures = new EveningPictures(renderer, files);
        final TorchLine torches = new TorchLine(pictures, files, renderer.getTextureStore());
        torches.show(view, way, 0);
        assertEquals(TorchLine.FEWEST, torches.getCount());
        torches.show(view, way, 100_000);
        assertEquals(TorchLine.MOST, torches.getCount());
        final int last = torches.getCount() - 1;
        torches.update(STEP, 0, 1);
        assertTrue(torches.getDistance(0) <= 0);
        torches.update(STEP, 0.5, 1);
        assertTrue(torches.getDistance(0) > torches.getDistance(last));
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 1024);
        torches.draw(commands, camera);
        assertTrue(commands.size() > 0);
        torches.update(STEP, 1, 1);
        assertTrue(torches.getDistance(last) >= Math.hypot(200, 800) + Math.hypot(200, 700));
        torches.close();
        pictures.close();
    }

    /**
     * Test that there are never too many rockets, and that they are forgotten at once.
     */
    @Test
    void testFireworks()
    {
        final Fireworks fireworks = new Fireworks(sounds::add);
        final Fireworks.Range place = new Fireworks.Range(300, 200, 400, 100);
        fireworks.update(STEP, -1, place);
        assertEquals(0, fireworks.getCount());
        int most = 0;
        for (int i = 0; i < 600; i++)
        {
            fireworks.update(STEP, 0.8, place);
            most = Math.max(most, fireworks.getCount());
        }
        assertTrue(most > 4 && most <= Fireworks.MOST);
        fireworks.clear();
        assertEquals(0, fireworks.getCount());
    }
}
