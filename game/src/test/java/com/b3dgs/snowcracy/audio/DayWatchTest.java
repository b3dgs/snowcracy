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
package com.b3dgs.snowcracy.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.snowcracy.calendar.Pace;
import com.b3dgs.snowcracy.events.EventType;
import com.b3dgs.snowcracy.events.Phase;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.season.Season;

/**
 * Test {@link DayWatch}.
 */
final class DayWatchTest
{
    /** The most steps to wait for something. */
    private static final int LIMIT = 400_000;
    /** The duration of a step, in seconds. */
    private static final double STEP = 0.05;
    /** The duration of a longer one, several minutes of the resort at the normal speed. */
    private static final double MINUTE = 5;

    /** The days. */
    private final Season season = TestArea.createSeason(TestArea.create(Start.DEVELOPED), true);
    /** What is heard. */
    private final List<Effect> heard = new ArrayList<>();
    /** The watch. */
    private final DayWatch watch = new DayWatch(heard::add);

    /**
     * Create the test.
     */
    DayWatchTest()
    {
        super();
        watch.update(season);
    }

    /**
     * Let something happen.
     * 
     * @param type The event.
     * @param phase How far it is.
     * @param other Whether it goes the other way.
     */
    private void happen(EventType type, Phase phase, boolean other)
    {
        final StateWriter writer = new StateWriter();
        writer.put("type", type);
        writer.put("phase", phase);
        writer.put("left", 4);
        writer.put("length", 4);
        writer.put("other", other);
        season.getEvents().read(new StateReader(new JsonReader().read(writer.end(), "test").asObject()));
        season.refresh();
        watch.update(season);
    }

    /**
     * Let the time pass.
     * 
     * @param speed The speed.
     */
    private void pass(int speed)
    {
        if (season.isPaused())
        {
            season.togglePause();
        }
        season.setSpeed(speed);
        season.update(speed == Pace.NORMAL ? MINUTE : STEP, false);
        watch.update(season);
    }

    /**
     * Test that a proposal and a success are good news, and that a trouble and a failure are not.
     */
    @Test
    void testEvents()
    {
        assertEquals(List.of(), heard, "The state at the start is no news");
        happen(EventType.RACE, Phase.OFFERED, false);
        happen(EventType.RACE, Phase.COMING, false);
        happen(EventType.RACE, Phase.RUNNING, false);
        assertEquals(List.of(Effect.POSTCARD, Effect.POSTCARD), heard);
        happen(EventType.STRIKE, Phase.RUNNING, false);
        happen(EventType.VIDEO, Phase.RUNNING, false);
        happen(EventType.PRESS, Phase.COMING, false);
        happen(EventType.PRESS, Phase.RUNNING, true);
        assertEquals(List.of(Effect.TROUBLE, Effect.POSTCARD, Effect.POSTCARD, Effect.TROUBLE),
                     heard.subList(2, heard.size()));
    }

    /**
     * Test that the start and the end of the winter are heard once, and the bell never when the days fly by.
     */
    @Test
    void testWinter()
    {
        for (int i = 0; i < LIMIT && !heard.contains(Effect.SEASON_ENDS); i++)
        {
            pass(2);
        }
        assertTrue(heard.contains(Effect.SEASON_ENDS));
        assertTrue(Collections.frequency(heard, Effect.SEASON_OPENS) <= 1);
        assertEquals(0, Collections.frequency(heard, Effect.BELL));
    }

    /**
     * Test that the bell rings when the lifts open, at noon and when they close, once each.
     */
    @Test
    void testBell()
    {
        int day = season.getMinute();
        final List<Integer> hours = new ArrayList<>();
        for (int i = 0; i < LIMIT && hours.size() < 6; i++)
        {
            pass(Pace.NORMAL);
            if (heard.remove(Effect.BELL))
            {
                hours.add(Integer.valueOf(season.getMinute() / 60));
            }
            day = Math.max(day, season.getMinute());
        }
        assertEquals(List.of(12, 17, 9, 12, 17, 9), hours);
        assertTrue(day > 23 * 60);
    }
}
