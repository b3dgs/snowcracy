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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.audio.Effect;
import com.b3dgs.snowcracy.avalanche.DangerLevel;
import com.b3dgs.snowcracy.calendar.Rhythm;
import com.b3dgs.snowcracy.crowd.PictureFiles;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.terrain.Terrain;
import com.b3dgs.snowcracy.viewer.MapCamera;
import com.b3dgs.snowcracy.viewer.PictureFrame;

/**
 * Test the avalanches of the map.
 */
final class AvalancheEffectsTest
{
    /** The width of the display. */
    private static final int WIDTH = 1280;
    /** The height of the display. */
    private static final int HEIGHT = 720;
    /** The duration of a step, in seconds. */
    private static final double STEP = 1.0 / 30;
    /** The light of the middle of the day. */
    private static final int LIGHT = 0xFFFFFFFF;

    /** The renderer. */
    private final RecordingBackend renderer = new RecordingBackend();
    /** The files of the pictures. */
    private final PictureFiles files = new PictureFiles(Game.createResources(), AvalancheEffects.FILES, Pause.NONE);
    /** The sounds played. */
    private final List<Effect> sounds = new ArrayList<>();
    /** How the map is seen. */
    private final MapCamera camera = new MapCamera();
    /** The area. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** Its view. */
    private final MapView view = TestArea.open(map, WIDTH, HEIGHT);

    /**
     * Create the test.
     */
    AvalancheEffectsTest()
    {
        super();
        camera.setFrame(PictureFrame.of(WIDTH, HEIGHT), WIDTH, HEIGHT);
    }

    /**
     * Count what is drawn.
     * 
     * @param effects The effects.
     * @return The number of draws.
     */
    private int draw(AvalancheEffects effects)
    {
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 1024);
        effects.draw(commands, camera, LIGHT, 1);
        return commands.size();
    }

    /**
     * Test that there are none without danger, and more with more danger, always in the light of the day.
     */
    @Test
    void testHours()
    {
        double before = 0;
        for (final DangerLevel level : DangerLevel.values())
        {
            final SlideHours hours = new SlideHours();
            final RandomSource random = new RandomSource(level.ordinal());
            double sum = 0;
            for (int i = 0; i < 400; i++)
            {
                hours.draw(random, level);
                assertTrue(hours.getCount() <= SlideHours.MOST);
                assertEquals(hours.getCount(), hours.count(SlideHours.FIRST - 1, SlideHours.LAST));
                assertEquals(0, hours.count(SlideHours.LAST, SlideHours.LAST + 60));
                assertEquals(0, hours.count(1439, 0), "Over midnight");
                sum += hours.getCount();
            }
            if (level == DangerLevel.LOW)
            {
                assertEquals(0, sum);
            }
            else
            {
                assertTrue(sum > before, level.name());
            }
            before = sum;
        }
    }

    /**
     * Test that the ways go down steep slopes over the forest, and that those close to a run are refused.
     */
    @Test
    void testPaths()
    {
        final Terrain terrain = map.getTerrain();
        final Resort resort = map.getEditor().getResort();
        final List<SlidePath> paths = SlideFinder.find(view);
        int free = 0;
        for (final SlidePath path : paths)
        {
            double altitude = Double.MAX_VALUE;
            double nearest = Double.MAX_VALUE;
            for (int i = 0; i < path.size(); i++)
            {
                final double x = path.getPoint(i).x();
                final double y = path.getPoint(i).y();
                final double next = terrain.getAltitude(x / Terrain.SIZE, y / Terrain.SIZE);
                assertTrue(next <= altitude, "It never climbs");
                altitude = next;
                for (final Run run : resort.runs())
                {
                    final int near = run.path().getNearest(path.getPoint(i));
                    nearest = Math.min(nearest, run.path().getPoint(near).getDistance(path.getPoint(i)));
                }
            }
            final double length = (path.size() - 1) * SlidePath.STEP;
            assertTrue(length >= SlideFinder.SHORTEST && length <= SlideFinder.LONGEST);
            if (SlideFinder.isFree(path, resort))
            {
                free++;
                assertTrue(nearest > 150, "A run at " + nearest);
            }
        }
        assertTrue(free > 5, free + " of " + paths.size());
        assertTrue(free < paths.size());
    }

    /**
     * Test an avalanche from the break to its track.
     */
    @Test
    void testSlide()
    {
        final SlidePictures pictures = new SlidePictures(renderer, files);
        final Slide slide = new Slide(pictures, renderer.getTextureStore());
        assertFalse(slide.isMoving());
        final SlidePath path = SlideFinder.find(view).get(0);
        slide.start(path, SlideFinder.SHORTEST, 100, 1);
        double front = 0;
        int most = 0;
        for (double time = 0; time < slide.getDuration(); time += STEP)
        {
            slide.update(STEP);
            assertTrue(slide.isMoving());
            assertTrue(slide.getFront() >= front);
            front = slide.getFront();
            most = Math.max(most, slide.getPuffs());
        }
        assertEquals(SlideFinder.SHORTEST, front, 1);
        assertTrue(most > 30, "A cloud");
        for (int i = 0; i < 4 / STEP; i++)
        {
            slide.update(STEP);
        }
        assertFalse(slide.isMoving(), "Only the track is left");
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 1024);
        slide.drawTrack(commands, camera, 1);
        assertTrue(commands.size() > 10);
        slide.clear();
        assertNull(slide.getPath());
        slide.close();
        pictures.close();
    }

    /**
     * Test that the avalanches of a dangerous day are seen while it is lived, and none when the days fly by.
     */
    @Test
    void testDays()
    {
        final Season season = TestArea.createSeason(map, true);
        final AvalancheEffects effects = new AvalancheEffects(renderer, files, sounds::add);
        assertEquals(0, draw(effects), "No area yet");
        effects.update(STEP);
        effects.show(season, map.getEditor().getResort(), view);
        int days = 0;
        while (days < 6)
        {
            season.setRhythm(Rhythm.SEASON);
            final double day = Math.floor(season.getTime());
            int steps = 0;
            while (Math.floor(season.getTime()) == day
                   || !season.getOperation().getDanger().isAtLeast(DangerLevel.HIGH))
            {
                // The time stops when the winter starts and ends.
                season.setSpeed(2);
                season.update(0.1, false);
                effects.update(0.1);
                steps++;
                assertTrue(steps < 5 || effects.getMoving() == 0, "Too fast to be seen");
            }
            days++;
            season.setRhythm(Rhythm.DAY);
            season.setSpeed(3);
            final double now = Math.floor(season.getTime());
            while (Math.floor(season.getTime()) == now && season.getMinute() < SlideHours.LAST)
            {
                season.update(STEP, false);
                effects.update(STEP);
                assertTrue(effects.getMoving() <= AvalancheEffects.MOVING);
            }
        }
        assertTrue(sounds.size() > days && sounds.stream().allMatch(sound -> sound == Effect.AVALANCHE));
        assertTrue(draw(effects) > 0, "The tracks");
        season.setRhythm(Rhythm.SEASON);
        season.setSpeed(2);
        for (int i = 0; i < 20; i++)
        {
            season.update(0.1, false);
            effects.update(0.1);
        }
        assertEquals(0, draw(effects));
        effects.close();
    }
}
