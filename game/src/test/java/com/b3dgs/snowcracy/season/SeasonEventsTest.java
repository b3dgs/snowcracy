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
import com.b3dgs.snowcracy.avalanche.DangerLevel;
import com.b3dgs.snowcracy.economy.Entry;
import com.b3dgs.snowcracy.calendar.Pace;
import com.b3dgs.snowcracy.events.EventType;
import com.b3dgs.snowcracy.events.Phase;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.operation.Automation;
import com.b3dgs.snowcracy.operation.Status;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * Tests what the events change in the season.
 */
final class SeasonEventsTest
{
    /** The most steps to wait for something. */
    private static final int LIMIT = 100_000;

    /** The map. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** The days. */
    private final Season season = TestArea.createSeason(map, true);

    /**
     * Create the test.
     */
    SeasonEventsTest()
    {
        super();
    }

    /**
     * Let something happen from now on.
     * 
     * @param type The event.
     */
    private void happen(EventType type)
    {
        final StateWriter writer = new StateWriter();
        writer.put("type", type);
        writer.put("phase", type.isOffer() ? Phase.OFFERED : Phase.RUNNING);
        writer.put("left", 4);
        writer.put("length", 4);
        writer.put("asking", true);
        season.getEvents().read(new StateReader(new JsonReader().read(writer.end(), "test").asObject()));
        season.refresh();
    }

    /**
     * Act on what happens.
     */
    private void act()
    {
        season.getEvents().act();
        season.refresh();
    }

    /**
     * Go to the first day of the winter with open lifts.
     */
    private void open()
    {
        int steps = 0;
        while (season.getOperation().countRuns() == 0 && steps < LIMIT)
        {
            if (season.isPaused())
            {
                season.togglePause();
            }
            season.setSpeed(2);
            TestArea.pass(season);
            steps++;
        }
        assertTrue(steps < LIMIT, "Nothing opens");
    }

    /**
     * Count the lifts in a state.
     * 
     * @param status The state.
     * @return The count.
     */
    private int count(Status status)
    {
        int lifts = 0;
        for (int i = 0; i < map.getEditor().getResort().lifts().size(); i++)
        {
            if (season.getOperation().getLift(i) == status)
            {
                lifts++;
            }
        }
        return lifts;
    }

    /**
     * Test that a power cut stops all the lifts, until generators are rented.
     */
    @Test
    void testPowerCut()
    {
        open();
        final int running = count(Status.OPEN);
        happen(EventType.POWER_CUT);
        assertEquals(0, count(Status.OPEN));
        assertTrue(count(Status.POWER) >= running);

        final long price = season.getEvents().getPrice();
        final long cash = season.getBudget().getCash();
        act();
        assertEquals(running, count(Status.OPEN));
        assertEquals(cash - price, season.getBudget().getCash());
        assertEquals(price, season.getBudget().getCurrent().get(Entry.EVENTS));
    }

    /**
     * Test that the steep runs are closed while avalanches threaten them.
     */
    @Test
    void testAvalanche()
    {
        open();
        final int runs = season.getOperation().countRuns();
        final int steep = season.getOperation().countSteep();
        happen(EventType.AVALANCHE);
        assertEquals(steep, season.getOperation().countSteep());
        assertTrue(season.getOperation().countRuns() <= runs - steep);
        assertTrue(season.getOperation().getDanger().isAtLeast(DangerLevel.CONSIDERABLE), "The level agrees with the closed runs");
        act();
        assertEquals(runs, season.getOperation().countRuns());
    }

    /**
     * Test the answers to what is proposed.
     */
    @Test
    void testOffer()
    {
        open();
        happen(EventType.CLASSES);
        season.getEvents().leave();
        assertNull(season.getEvents().getType());
        happen(EventType.CLASSES);
        act();
        assertEquals(Phase.COMING, season.getEvents().getPhase());
        assertEquals(0, season.getBudget().getCurrent().get(Entry.GAINS));
    }

    /**
     * Test that the time waits for the player only when it is asked, and that an event tells what it is.
     */
    @Test
    void testNotice()
    {
        season.toggle(Automation.EVENTS);
        assertFalse(season.getOperation().getOrders().isAutomatic(Automation.EVENTS));
        season.togglePause();
        season.setSpeed(2);
        int steps = 0;
        while (season.getNotice() != Notice.EVENT && steps < LIMIT)
        {
            if (season.isPaused())
            {
                season.togglePause();
            }
            season.update(0.04, false);
            steps++;
        }
        assertTrue(steps < LIMIT, "Nothing happens");
        assertTrue(season.isPaused());
        assertNotNull(season.getEvents().getType());
    }

    /**
     * Test that what happens stops the days that fly by, also when the game answers by itself, and lets the time run where
     * the hours are lived.
     */
    @Test
    void testStop()
    {
        season.setSpeed(Pace.FLYING);
        while (season.getNotice() != Notice.EVENT)
        {
            if (season.isPaused())
            {
                season.togglePause();
            }
            season.update(0.04, false);
        }
        assertTrue(season.isPaused());
        assertNotNull(season.getEvents().getType());

        while (season.getEvents().getType() != null)
        {
            season.setSpeed(Pace.FAST);
            season.update(1, false);
        }
        while (season.isWinter() && season.getEvents().getType() == null)
        {
            season.update(1, false);
        }
        assertFalse(season.isWinter() && season.isPaused());
    }
}
