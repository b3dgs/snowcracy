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
package com.b3dgs.snowcracy.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.snowcracy.calendar.DayHours;
import com.b3dgs.snowcracy.calendar.Rhythm;
import com.b3dgs.snowcracy.economy.Entry;
import com.b3dgs.snowcracy.evening.Act;
import com.b3dgs.snowcracy.evening.Outlook;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.operation.Automation;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * Test the evenings of the holidays in the season.
 */
final class SeasonEveningTest
{
    /** The duration of a step, in seconds. */
    private static final double STEP = 0.05;
    /** The most steps to wait for something. */
    private static final int LIMIT = 200_000;
    /** The highest speed of the season. */
    private static final int FAST = 2;

    /** The map. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** The days. */
    private final Season season = TestArea.createSeason(map, true);

    /**
     * Create the test.
     */
    SeasonEveningTest()
    {
        super();
    }

    /**
     * Let a step pass, whatever stops the time.
     */
    private void step()
    {
        if (season.isPaused())
        {
            season.togglePause();
        }
        season.update(STEP, false);
    }

    /**
     * Go to the next evening that is planned, without showing those before it.
     */
    private void goToEvening()
    {
        final int day = season.getDate().number();
        season.getEvening().watch(null);
        season.setRhythm(Rhythm.SEASON);
        season.setSpeed(FAST);
        int steps = 0;
        while ((season.getDate().number() == day || season.getEvening().getOutlook() != Outlook.PLANNED)
               && steps < LIMIT)
        {
            step();
            steps++;
        }
        assertTrue(steps < LIMIT, "No evening");
        season.getEvening().watch(Act.DESCENT);
    }

    /**
     * Let the rest of the day pass.
     * 
     * @return How long the evening is seen, in seconds.
     */
    private double watch()
    {
        final int day = season.getDate().number();
        double seconds = 0;
        while (season.getDate().number() == day)
        {
            step();
            seconds += season.getEvening().getAct() == null ? 0 : STEP;
        }
        return seconds;
    }

    /**
     * Test that the evening is on a Friday of the holidays, and that it is paid once, not when the rule is unticked.
     */
    @Test
    void testPaid()
    {
        goToEvening();
        assertEquals(season.getEvening().getRules().weekday(), season.getDate().getWeekday());
        assertNotNull(season.getRules().calendar().getHoliday(season.getDate()));
        assertNotNull(season.getEvening().getDescent());
        season.toggle(Automation.EVENTS);
        final long before = season.getBudget().getCurrent().get(Entry.EVENTS);
        season.toggle(Automation.EVENING);
        assertEquals(Outlook.NONE, season.getEvening().getOutlook());
        season.toggle(Automation.EVENING);
        assertEquals(Outlook.PLANNED, season.getEvening().getOutlook());
        final long cost = season.getEvening().getCost();
        assertTrue(cost > 0);
        watch();
        assertEquals(before + cost, season.getBudget().getCurrent().get(Entry.EVENTS));
        assertEquals(Outlook.NONE, season.getEvening().getOutlook());
    }

    /**
     * Test that the time slows down for each evening at the first speed, and only for the first one of a winter at the
     * others.
     */
    @Test
    void testSlow()
    {
        final double whole = season.getEvening().getRules().seconds();
        goToEvening();
        assertEquals(whole, watch(), 2);
        goToEvening();
        assertEquals(0, watch());
        goToEvening();
        season.setSpeed(0);
        assertEquals(whole, watch(), 2);
    }

    /**
     * Test that a choice of the speed lets the time fly again, and that the clock shows the minutes before.
     */
    @Test
    void testSkip()
    {
        goToEvening();
        while (season.getEvening().getAct() == null)
        {
            step();
        }
        assertEquals(Act.DESCENT, season.getEvening().getAct());
        for (int i = 0; i < 60; i++)
        {
            step();
        }
        assertEquals(20, season.getMinute() / DayHours.MINUTES);
        assertTrue(season.getMinute() % DayHours.MINUTES > 0);
        season.setSpeed(FAST);
        assertNull(season.getEvening().getAct());
        assertEquals(0, watch());
    }

    /**
     * Test that only the fireworks are waited for in the town.
     */
    @Test
    void testTown()
    {
        goToEvening();
        season.getEvening().watch(Act.FIREWORKS);
        while (season.getEvening().getAct() == null)
        {
            step();
        }
        assertEquals(Act.FIREWORKS, season.getEvening().getAct());
    }

    /**
     * Test that the evening also lasts for who lives the days at a high speed, and that it does not at a low one.
     */
    @Test
    void testDay()
    {
        goToEvening();
        season.setRhythm(Rhythm.DAY);
        season.setSpeed(3);
        assertEquals(season.getEvening().getRules().seconds(), watch(), 2);
        goToEvening();
        season.setRhythm(Rhythm.DAY);
        season.setSpeed(0);
        assertTrue(watch() > season.getEvening().getRules().seconds());
    }

    /**
     * Test that an evening already shown is not shown again in a saved game.
     */
    @Test
    void testSaved()
    {
        goToEvening();
        watch();
        final EveningWatch other = new EveningWatch();
        final StateWriter writer = new StateWriter();
        writer.put("evening", season.getDate().number() - 1);
        other.read(new StateReader(new JsonReader().read(writer.end(), "test").asObject()));
        goToEvening();
        other.look(season.getEvening());
        final double start = DayHours.getPassed(20);
        assertEquals(start + 0.5, other.pass(start, 0.5, 1, season.getDate().number(), false));
        assertFalse(other.isSlow());
        assertTrue(other.pass(start, 0.5, 1, season.getDate().number(), true) < start + 0.1);
        assertTrue(other.isSlow());
        assertFalse(new EveningWatch().follow(1));
    }
}
