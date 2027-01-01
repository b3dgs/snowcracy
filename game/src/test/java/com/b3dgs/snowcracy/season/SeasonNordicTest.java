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
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.snowcracy.economy.Entry;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.nordic.NordicDay;
import com.b3dgs.snowcracy.operation.Automation;
import com.b3dgs.snowcracy.operation.Order;
import com.b3dgs.snowcracy.operation.Status;
import com.b3dgs.snowcracy.resort.TestTrail;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * Test the cross-country ski trails of a {@link Season}.
 */
final class SeasonNordicTest
{
    /** A part of a day at the highest speed, in seconds. */
    private static final double STEP = 0.1;
    /** More steps than a winter needs to start. */
    private static final int LIMIT = 20_000;

    /** The area. */
    private final PisteMap map;
    /** Its days. */
    private final Season season;

    /**
     * Create the test: a town without any lift, so that the trails are all there is.
     */
    SeasonNordicTest()
    {
        super();
        map = TestArea.create(Start.EMPTY);
        season = TestArea.createSeason(map, false);
    }

    /**
     * Get the trail today.
     * 
     * @return What it is.
     */
    private NordicDay.State getTrail()
    {
        return season.getNordic().getToday().getTrail(0);
    }

    /**
     * Go on, whatever stops the time.
     */
    private void update()
    {
        update(season);
    }

    /**
     * Go on, whatever stops the time.
     * 
     * @param days The days.
     */
    private static void update(Season days)
    {
        if (days.isPaused())
        {
            days.togglePause();
            days.setSpeed(2);
        }
        days.update(STEP, true);
    }

    /**
     * Test a trail from its plan to the end of its first winter: built with the works, opened by the snow, with skiers
     * who pay, and kept until the next works.
     */
    @Test
    void testWinter()
    {
        TestTrail.add(map.getEditor());
        season.refresh();
        assertEquals(Status.PLANNED, getTrail().status());
        assertTrue(season.getNordic().isRemovable(0));
        final long planned = season.getBudget().getPlanned(map.getEditor().getResort());
        assertEquals(season.getBudget().getPrices().getTrailCost(getTrail().length()), planned);

        while (!season.isWinter())
        {
            assertEquals(0, season.getNordic().countSkiers());
            update();
        }
        assertEquals(0, season.getBudget().getPlanned(map.getEditor().getResort()));
        assertFalse(season.getNordic().isRemovable(0), "It is built, and it is the winter");

        int open = 0;
        int skiers = 0;
        while (season.isWinter())
        {
            final boolean snow = getTrail().depth() >= season.getNordic().getRules().depth();
            assertEquals(snow ? Status.OPEN : Status.SNOW, getTrail().status());
            assertTrue(season.getNordic().countSkiers() <= season.getNordic().getToday().getRoom());
            open += snow ? 1 : 0;
            skiers = Math.max(skiers, season.getNordic().countSkiers());
            update();
        }
        assertTrue(open > 0, "Never enough snow");
        assertTrue(skiers > 0, "Nobody came");
        assertEquals(0, season.getNordic().countSkiers());
        assertTrue(season.getReport().getGliders() > skiers);
        assertTrue(season.getReport().getAccounts().get(Entry.TRAILS) > 0);
        while (getTrail().status() != Status.SEASON)
        {
            update();
        }
        assertEquals(0, season.getNordic().getToday().getRoom());
    }

    /**
     * Tell whether people stay in the town on a day with enough snow for the trails.
     * 
     * @param days The days.
     * @return <code>true</code> if it is so.
     */
    private static boolean isBusy(Season days)
    {
        final Site town = days.getTown();
        return days.isWinter()
               && days.getVisitors().getSummary().getPeople() > days.getVisitors().getSummary().getDayVisitors()
               && days.getSnowpack().getDepth(town.altitude(), town.exposure()) > 2 * days.getNordic().getRules().depth();
    }

    /**
     * Get how satisfied the visitors are on a day when no run is open.
     * 
     * @param trail Whether there is a cross-country ski trail.
     * @return The satisfaction, from 0 to 1.
     */
    private static double close(boolean trail)
    {
        final PisteMap resort = TestArea.create(Start.DEVELOPED);
        final Season days = TestArea.createSeason(resort, true);
        if (trail)
        {
            TestTrail.add(resort.getEditor());
        }
        days.refresh();
        int steps = 0;
        while (!isBusy(days))
        {
            update(days);
            steps++;
            assertTrue(steps < LIMIT, "Nobody came");
        }
        // The guests are in the town, and everything above it closes.
        days.toggle(Automation.OPENING);
        resort.getEditor()
              .getResort()
              .runs()
              .forEach(run -> days.getOperation().getOrders().setRun(run, Order.CLOSED));
        final int next = days.getDate().number() + 1;
        while (days.getDate().number() < next)
        {
            update(days);
        }
        assertEquals(0, days.getOperation().countRuns());
        assertEquals(trail, days.getNordic().countSkiers() > days.getNordic().getSkiers(), "The guests use the trail");
        return days.getVisitors().getSummary().getSatisfaction();
    }

    /**
     * Test that the guests of the town use the trail when no run is open, and that the day is then no longer a lost one.
     */
    @Test
    void testClosedRuns()
    {
        final double with = close(true);
        final double without = close(false);
        assertTrue(with > without, () -> with + " and without: " + without);
    }

    /**
     * Test that a saved game keeps the trails, built, with those who are there today.
     */
    @Test
    void testSaved()
    {
        TestTrail.add(map.getEditor());
        season.refresh();
        while (season.getNordic().countSkiers() == 0)
        {
            update();
        }
        final StateWriter resort = new StateWriter();
        map.getEditor().write(resort);
        final StateWriter days = new StateWriter();
        season.write(days);

        final PisteMap other = TestArea.create(Start.EMPTY);
        final Season next = TestArea.createSeason(other, false);
        other.getEditor().read(read(resort));
        next.read(read(days));
        next.refresh();

        assertEquals(map.getEditor().getResort().trails().get(0).name(),
                     other.getEditor().getResort().trails().get(0).name());
        assertEquals(Status.OPEN, next.getNordic().getToday().getTrail(0).status());
        assertEquals(season.getNordic().countSkiers(), next.getNordic().countSkiers());
        assertNotNull(next.getNordic().getRules());
    }

    /**
     * Read what was written.
     * 
     * @param file What was written.
     * @return What reads it.
     */
    private static StateReader read(StateWriter file)
    {
        return new StateReader(new JsonReader().read(file.end(), "test").asObject());
    }
}
