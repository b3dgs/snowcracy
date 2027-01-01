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

import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.economy.Treasury;
import com.b3dgs.snowcracy.goals.Goal;
import com.b3dgs.snowcracy.map.Neighbor;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.resort.Grade;

/**
 * Test what the player aims for and must avoid, in {@link Season}.
 */
final class SeasonGoalsTest
{
    /** A part of a day at the highest speed, in seconds. */
    private static final double STEP = 0.4;

    /** The area with a resort. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** Its days. */
    private final Season season = TestArea.createSeason(map, true);

    /**
     * Create the test.
     */
    SeasonGoalsTest()
    {
        super();
    }

    /**
     * Let the time run until it stops by itself.
     */
    private void run()
    {
        season.setSpeed(2);
        while (!season.isPaused())
        {
            season.update(STEP, true);
        }
    }

    /**
     * Test that what is there at the start is achieved and not told, and that the winter gives new stamps.
     */
    @Test
    void testGoals()
    {
        assertTrue(season.getGoals().getLevel(Goal.RUNS) > 0);
        assertNull(season.getGoals().getNew(season.getDate().number()));
        assertEquals(0, season.getGoals().getLevel(Goal.WINTERS));
        assertEquals(0, season.getGoals().getBest(Goal.VISITORS), 0);
        run();
        assertEquals(Notice.WINTER_STARTS, season.getNotice());
        run();
        assertEquals(Notice.WINTER_ENDS, season.getNotice());
        assertEquals(1, season.getGoals().getLevel(Goal.WINTERS));
        assertEquals(1, season.getGoals().getBest(Goal.WINTERS), 0);
        assertEquals(season.getReport().getAttendance().getPeople(), season.getGoals().getBest(Goal.VISITORS), 0);
        assertTrue(season.getGoals().getBest(Goal.SATISFACTION) > 0);
        assertTrue(season.getGoals().getBest(Goal.PROFIT) > 0);
        assertNotNull(season.getGoals().getNew(season.getDate().number()));
        assertFalse(season.getBudget().isLost());
    }

    /**
     * Test that a game saved before the goals starts with what it has.
     */
    @Test
    void testOlder()
    {
        final int count = season.getGoals().count();
        TestArea.change(season, "\"goals\"", "\"unknown\"");
        assertEquals(count, season.getGoals().count());
        assertNull(season.getGoals().getNew(season.getDate().number()));
    }

    /**
     * Test that a ski route is not one of the levels of runs.
     */
    @Test
    void testRoutes()
    {
        assertTrue(season.getGoals().getBest(Goal.COLORS) > 1);
        final PisteMap routes = TestArea.create(Start.DEVELOPED);
        final int count = routes.getEditor().getResort().runs().size();
        for (int i = 1; i < count; i++)
        {
            routes.getEditor().setGrade(i, Grade.ROUTE);
        }
        assertEquals(1, TestArea.createSeason(routes, true).getGoals().getBest(Goal.COLORS), 0);
    }

    /**
     * Test that a debt stops the time once, and is forgotten once it is paid.
     */
    @Test
    void testDebt()
    {
        final Treasury treasury = season.getBudget().getTreasury();
        TestArea.setCash(season, -1_000_000);
        assertNull(treasury.getSolvency().getLastDay());
        run();
        assertEquals(Notice.DEBT, season.getNotice());
        final GameDate last = treasury.getSolvency().getLastDay();
        assertTrue(last.number() > season.getDate().number());
        TestArea.setCash(season, treasury.getCash());
        assertEquals(last, treasury.getSolvency().getLastDay(), "It is saved");
        TestArea.setCash(season, 50_000_000);
        run();
        assertEquals(Notice.WINTER_STARTS, season.getNotice());
        assertEquals(last, treasury.getSolvency().getLastDay(), "The bank waits to be sure");
        run();
        assertEquals(Notice.WINTER_ENDS, season.getNotice());
        assertNull(treasury.getSolvency().getLastDay());
    }

    /**
     * Test that a bankrupt resort lives no more day: the time stays stopped, and nothing can be borrowed nor bought, in
     * the saved game too.
     */
    @Test
    void testBankrupt()
    {
        TestArea.lose(season);
        assertEquals(Notice.BANKRUPT, season.getNotice());
        assertFalse(season.isWinter());
        assertNotNull(season.getReport().getAccounts());
        TestArea.setCash(season, 1_000_000_000);
        assertTrue(season.getBudget().isLost());
        final GameDate end = season.getDate();
        season.togglePause();
        assertTrue(season.isPaused());
        season.setSpeed(2);
        assertTrue(season.isPaused());
        season.update(100, false);
        assertEquals(end, season.getDate());
        assertFalse(season.getBudget().getTreasury().canBorrow());

        final Neighbor neighbor = map.getNeighbors().get(0);
        final PisteMap beside = map.createNeighbor(neighbor);
        assertFalse(season.merge(season.prepare(beside.getTerrain(), beside.getEditor(), neighbor.share())));
    }
}
