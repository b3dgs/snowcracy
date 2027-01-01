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
package com.b3dgs.snowcracy.avalancheview;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.audio.Effect;
import com.b3dgs.snowcracy.calendar.Pace;
import com.b3dgs.snowcracy.crowd.PictureFiles;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.operation.Automation;
import com.b3dgs.snowcracy.resort.TestBlast;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.viewer.MapCamera;
import com.b3dgs.snowcracy.viewer.PictureFrame;

/**
 * Test {@link BlastEffects}.
 */
final class BlastEffectsTest
{
    /** The width of the display. */
    private static final int WIDTH = 1280;
    /** The height of the display. */
    private static final int HEIGHT = 720;
    /** The duration of a step, in seconds. */
    private static final double STEP = 1.0 / 30;

    /** The renderer. */
    private final RecordingBackend renderer = new RecordingBackend();
    /** The sounds played. */
    private final List<Effect> sounds = new ArrayList<>();
    /** The pictures. */
    private final SlidePictures pictures = new SlidePictures(renderer,
                                                            new PictureFiles(Game.createResources(),
                                                                             AvalancheEffects.FILES,
                                                                             Pause.NONE));
    /** The effects. */
    private final BlastEffects effects = new BlastEffects(pictures, renderer.getTextureStore(), sounds::add);
    /** The area. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** Its view. */
    private final MapView view = TestArea.open(map, WIDTH, HEIGHT);
    /** The charges of its line. */
    private final int charges = TestBlast.add(map.getEditor(), TestArea.TERRAIN).drops().size();
    /** Its days. */
    private final Season season = TestArea.createSeason(map, true);

    /**
     * Create the test.
     */
    BlastEffectsTest()
    {
        super();
    }

    /**
     * Let time pass for the effects only.
     * 
     * @param seconds The time, in seconds.
     * @param slow Whether the days can be followed.
     */
    private void update(double seconds, boolean slow)
    {
        for (double time = 0; time < seconds; time += STEP)
        {
            effects.update(season, map.getEditor().getResort(), view, STEP, slow);
        }
    }

    /**
     * Let the days fly until the line can be used.
     */
    private void fly()
    {
        while (!season.getBlasts().isReady(0))
        {
            season.setSpeed(Pace.FLYING);
            season.update(0.1, false);
        }
        season.setSpeed(Pace.NORMAL);
    }

    /**
     * Count what is drawn over the runs.
     * 
     * @return The count.
     */
    private int draw()
    {
        final MapCamera camera = new MapCamera();
        camera.setFrame(PictureFrame.of(WIDTH, HEIGHT), WIDTH, HEIGHT);
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 1024);
        effects.drawFront(commands, camera, view, SlidePictures.BRIGHT);
        return commands.size();
    }

    /**
     * Test that a line the player uses is seen at once, even while the time is stopped, and that each charge is heard.
     */
    @Test
    void testAsked()
    {
        season.toggle(Automation.BLASTING);
        fly();
        update(STEP, true);
        assertEquals(0, effects.getRides());
        assertEquals(0, draw());
        season.getBlasts().fire(0);
        update(0.5, true);
        assertEquals(1, effects.getRides());
        assertTrue(draw() > 0, "The carrier");
        update(12, true);
        assertEquals(0, effects.getRides());
        assertEquals(charges, sounds.size());
        assertTrue(sounds.stream().allMatch(sound -> sound == Effect.BLAST));
        update(5, true);
        assertEquals(charges, sounds.size(), "Once");
        effects.close();
        pictures.close();
    }

    /**
     * Test that what was used before the game is shown, or while the days fly by, is not shown.
     */
    @Test
    void testMissed()
    {
        season.toggle(Automation.BLASTING);
        fly();
        season.getBlasts().fire(0);
        assertFalse(season.getBlasts().getFired().isEmpty());
        update(1, false);
        update(1, true);
        assertEquals(0, effects.getRides());
        assertTrue(sounds.isEmpty());
        effects.close();
        pictures.close();
    }

    /**
     * Test that a line that works by itself is seen on each day it does, when the day opens.
     */
    @Test
    void testAutomatic()
    {
        int seen = 0;
        int rides = 0;
        while (seen < 3)
        {
            season.setSpeed(1);
            final int day = season.getDate().number();
            season.update(1, false);
            effects.update(season, map.getEditor().getResort(), view, 0, true);
            if (season.getDate().number() != day && season.getBlasts().isFired(0))
            {
                seen++;
            }
            rides += effects.getRides();
            effects.clear();
        }
        assertEquals(seen, rides);
        effects.close();
        pictures.close();
    }
}
