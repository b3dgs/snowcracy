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
package com.b3dgs.snowcracy.fleetview;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.calendar.Pace;
import com.b3dgs.snowcracy.crowd.PictureFiles;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.viewer.MapCamera;
import com.b3dgs.snowcracy.viewer.PictureFrame;

/**
 * Test the snow groomers at night.
 */
final class GroomerEffectsTest
{
    /** The width of the display. */
    private static final int WIDTH = 1280;
    /** The height of the display. */
    private static final int HEIGHT = 720;
    /** The duration of a step, in seconds. */
    private static final double STEP = 1.0 / 30;
    /** The steps at the flying speed before the middle of a winter. */
    private static final int SETTLED = 150;
    /** Less than a pixel. */
    private static final double CLOSE = 0.01;

    /** The renderer. */
    private final RecordingBackend renderer = new RecordingBackend();
    /** The files of the pictures. */
    private final PictureFiles files = new PictureFiles(Game.createResources(), GroomerEffects.FILES, Pause.NONE);
    /** The shapes. */
    private final Shapes shapes = new Shapes(renderer.getTextureStore());
    /** How the map is seen. */
    private final MapCamera camera = new MapCamera();

    /**
     * Create the test.
     */
    GroomerEffectsTest()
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
    private int draw(GroomerEffects effects)
    {
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 8192);
        effects.draw(commands, shapes, camera);
        return commands.size();
    }

    /**
     * Get the most groomers seen at once in a day.
     * 
     * @param effects The effects.
     * @param season The days.
     * @return The count.
     */
    private int countDay(GroomerEffects effects, Season season)
    {
        int most = 0;
        final int day = season.getDate().number();
        while (season.getDate().number() == day)
        {
            TestArea.pass(season);
            effects.update(STEP);
            if (!season.isNight())
            {
                assertEquals(0, effects.count(), "By day");
                assertEquals(0, draw(effects));
            }
            if (effects.count() > most)
            {
                most = effects.count();
                assertTrue(draw(effects) > most, "The machines and their lights");
            }
        }
        return most;
    }

    /**
     * Test a winter night: a machine is seen for each one that has runs to groom, more once the player has more, none by
     * day, in summer, nor while the days fly by.
     */
    @Test
    void testNight()
    {
        final PisteMap map = TestArea.create(Start.DEVELOPED);
        final MapView view = TestArea.open(map, WIDTH, HEIGHT);
        final Season season = TestArea.createSeason(map, true);
        final GroomerEffects effects = new GroomerEffects(renderer, files);
        effects.update(STEP);
        assertEquals(0, draw(effects), "No area yet");
        effects.show(season, map.getEditor().getResort(), view);
        season.setSpeed(Pace.FAST);
        if (!season.isWinter())
        {
            assertEquals(0, countDay(effects, season), "Out of the winter");
        }
        // Well into the winter, when the runs stay open.
        for (int days = 0; days < SETTLED || countShifts(season) < 2; days += season.isWinter() ? 1 : 0)
        {
            season.setSpeed(Pace.FLYING);
            TestArea.pass(season);
            effects.update(STEP);
            assertEquals(0, effects.count(), "The days fly by");
        }
        season.setSpeed(Pace.FAST);
        countDay(effects, season);
        final int expected = countShifts(season);
        assertTrue(expected > 1, "Several machines go out");
        assertEquals(expected, countDay(effects, season));
        effects.close();
    }

    /**
     * Test the way of a machine: every run once, from the town and back, without a jump, and slow enough to be seen.
     */
    @Test
    void testRound()
    {
        final PisteMap map = TestArea.create(Start.DEVELOPED);
        final MapView view = TestArea.open(map, WIDTH, HEIGHT);
        final Resort resort = map.getEditor().getResort();
        final List<Integer> runs = new ArrayList<>(IntStream.range(0, resort.runs().size()).boxed().toList());
        Collections.reverse(runs);
        final List<Leg> legs = new WayMap(resort).plan(view, runs);
        assertEquals(runs.size(), legs.stream().filter(Leg::isWork).count());
        final Leg first = legs.get(0);
        final Leg last = legs.get(legs.size() - 1);
        assertEquals(view.getX(resort.stations().get(0).getPoint()), first.getX(0), CLOSE);
        assertEquals(first.getX(0), last.getX(last.size() - 1), CLOSE);
        assertEquals(first.getY(0), last.getY(last.size() - 1), CLOSE);
        for (int i = 1; i < legs.size(); i++)
        {
            final Leg before = legs.get(i - 1);
            assertEquals(before.getX(before.size() - 1), legs.get(i).getX(0), CLOSE);
            assertEquals(before.getY(before.size() - 1), legs.get(i).getY(0), CLOSE);
        }

        final Round round = new Round(legs, GroomerEffects.NIGHT);
        assertEquals(GroomerEffects.NIGHT, last.getEnd(), CLOSE);
        final Spot spot = new Spot();
        for (final int passes : new int[]
        {
            1, 5
        })
        {
            round.locate(0, passes, spot);
            double x = spot.x;
            double y = spot.y;
            int work = 0;
            final int steps = 20_000;
            for (int i = 1; i <= steps; i++)
            {
                round.locate(GroomerEffects.NIGHT * i / steps, passes, spot);
                assertTrue(Math.hypot(spot.x - x, spot.y - y) < 8, "No jump");
                assertEquals(1, Math.hypot(spot.headX, spot.headY), CLOSE);
                x = spot.x;
                y = spot.y;
                work += spot.work ? 1 : 0;
            }
            assertTrue(work > 0.64 * steps, "Most of the night is spent on the runs");
        }
    }

    /**
     * Test the side a machine is seen from.
     */
    @Test
    void testSide()
    {
        assertEquals(0, GroomerPictures.getSide(1, 0.1));
        assertEquals(1, GroomerPictures.getSide(1, 1));
        assertEquals(2, GroomerPictures.getSide(0, 1), "Down the map");
        assertEquals(4, GroomerPictures.getSide(-1, -0.1));
        assertEquals(6, GroomerPictures.getSide(0, -1));
        assertFalse(GroomerEffects.FILES.isEmpty());
    }

    /**
     * Get the machines that go out in the night.
     * 
     * @param season The days.
     * @return Their count.
     */
    private static int countShifts(Season season)
    {
        return season.getOperation().getCare().getShifts(season.getSnowDay()).size();
    }
}
