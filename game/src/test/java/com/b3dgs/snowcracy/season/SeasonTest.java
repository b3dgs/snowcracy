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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.calendar.Rhythm;
import com.b3dgs.snowcracy.economy.Entry;
import com.b3dgs.snowcracy.map.Neighbor;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.operation.Status;
import com.b3dgs.snowcracy.resort.GroundPoint;

/**
 * Test {@link Season}.
 */
final class SeasonTest
{
    /** The duration of a step, in seconds. */
    private static final double STEP = 1.0 / 60;
    /** More steps than a stop needs. */
    private static final int LIMIT = 1_000_000;

    /** The area with a resort. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** Its days. */
    private final Season season = TestArea.createSeason(map, true);

    /**
     * Create the test.
     */
    SeasonTest()
    {
        super();
    }

    /**
     * Let the time run until it stops by itself.
     * 
     * @param days The days.
     * @return The time of the player, in seconds.
     */
    private static double run(Season days)
    {
        days.setSpeed(2);
        int steps = 0;
        while (!days.isPaused() && steps < LIMIT)
        {
            days.update(STEP, false);
            steps++;
        }
        assertTrue(steps < LIMIT, "The time never stops");
        return steps * STEP;
    }

    /**
     * Test that the time waits for the player, then goes at the speed asked.
     */
    @Test
    void testPause()
    {
        final GameDate first = season.getDate();
        assertEquals(season.getCalendar().start(), first);
        assertEquals(Notice.START, season.getNotice());
        assertEquals(season.getDate().number(), season.getTime(), "Nothing of the day is passed");
        season.update(1000, false);
        assertEquals(first, season.getDate());

        season.togglePause();
        assertNull(season.getNotice());
        final double day = season.getCalendar().pace().daySeconds();
        season.update(day * 1.01, true);
        assertEquals(first.plus(1), season.getDate());
        season.setSpeed(1);
        assertEquals(1, season.getSpeed());
        season.update(day, true);
        assertEquals(first.plus(4), season.getDate());
        season.setSpeed(99);
        assertEquals(2, season.getSpeed());
        season.togglePause();
        season.update(day, true);
        assertEquals(first.plus(4), season.getDate());
    }

    /**
     * Test that days with nothing to do run fast, unless the player places something.
     */
    @Test
    void testQuiet()
    {
        season.togglePause();
        season.update(STEP, true);
        assertFalse(season.isQuiet());
        season.update(1, false);
        assertTrue(season.isQuiet());
        assertEquals(5, season.getDate().number() - season.getCalendar().start().number());
    }

    /**
     * Test a whole year: the start of the winter, its end with its report, then the next one.
     */
    @Test
    void testYear()
    {
        run(season);
        assertEquals(Notice.WINTER_STARTS, season.getNotice());
        assertTrue(season.getCalendar().winter().isStart(season.getDate()));
        assertTrue(season.isWinter());

        final double winter = run(season);
        assertEquals(Notice.WINTER_ENDS, season.getNotice());
        assertFalse(season.isWinter());
        final WinterReport report = season.getReport();
        assertEquals(146, report.getDays());
        assertTrue(report.getOpenDays() > 30, () -> report.getOpenDays() + " open days");
        assertTrue(report.getTopDepth() > report.getTownDepth());
        assertTrue(winter < 130, () -> winter + " s at the highest speed");
        assertEquals(Status.SEASON, season.getOperation().getLift(0));

        final int year = season.getDate().getYear();
        run(season);
        assertEquals(Notice.WINTER_STARTS, season.getNotice());
        assertEquals(year, season.getDate().getYear());
        assertNotEquals(report, season.getReport());
    }

    /**
     * Test that the plan is built when the winter starts, that what is built stays until the works, and that what is
     * planned in winter waits.
     */
    @Test
    void testBuild()
    {
        final PisteMap area = TestArea.create(Start.EMPTY);
        final Season days = TestArea.createSeason(area, false);
        final GroundPoint town = area.getEditor().getResort().stations().get(0).getPoint();
        assertEquals(TestArea.TERRAIN.getBase() + TestArea.TERRAIN.getRise(), days.getTop().altitude());
        area.getEditor().add(area.getEditor().draftLift(List.of(town, new GroundPoint(town.x(), town.y() + 1500)), null));
        final int revision = days.getRevision();
        days.refresh();
        assertNotEquals(revision, days.getRevision());
        assertEquals(Status.PLANNED, days.getOperation().getLift(0));
        assertTrue(days.isLiftRemovable(0));
        assertTrue(days.getTop().altitude() > days.getTown().altitude());

        run(days);
        assertNotEquals(Status.PLANNED, days.getOperation().getLift(0));
        assertFalse(days.isLiftRemovable(0));
        assertFalse(area.getEditor().isUndoable());

        area.getEditor().add(area.getEditor().draftLift(List.of(town, new GroundPoint(town.x() + 700, town.y() + 1300)), null));
        days.refresh();
        assertEquals(Status.PLANNED, days.getOperation().getLift(1));
        assertTrue(days.isLiftRemovable(1));

        run(days);
        assertTrue(days.isLiftRemovable(0));
    }

    /**
     * Test that the same area always has the same days.
     */
    @Test
    void testSame()
    {
        final Season other = TestArea.createSeason(TestArea.create(Start.DEVELOPED), true);
        run(season);
        run(season);
        run(other);
        run(other);
        assertEquals(season.getReport().getOpenDays(), other.getReport().getOpenDays());
        assertEquals(season.getSnowpack().getDepths(), other.getSnowpack().getDepths());
        assertEquals(season.getWeather(0), other.getWeather(0));
    }

    /**
     * Test a day lived from hour to hour: its own speeds, never faster by itself, the lifts closed in the night, the
     * next date after midnight, and the weather that stays until the morning.
     */
    @Test
    void testDay()
    {
        final GameDate first = season.getDate();
        season.setRhythm(Rhythm.DAY);
        assertTrue(season.isPaused(), "The time stays stopped");
        assertEquals(9 * 60, season.getMinute());
        season.setSpeed(99);
        assertEquals(3, season.getSpeed());
        assertFalse(season.isNight());

        // Three minutes for a day.
        season.update(60, false);
        assertFalse(season.isQuiet());
        assertEquals(first, season.getDate());
        int revision = season.getRevision();
        while (!season.isNight())
        {
            season.update(STEP, false);
        }
        assertEquals(17 * 60.0, season.getMinute(), 10.0);
        assertTrue(season.getRevision() > revision, "It is shown");
        assertEquals(first, season.getClockDate());

        revision = season.getRevision();
        while (season.getClockDate().equals(first))
        {
            season.update(STEP, false);
        }
        assertEquals(0.0, season.getMinute(), 10.0);
        assertTrue(season.getRevision() > revision);
        assertTrue(season.isNight());
        assertEquals(first, season.getDate(), "The weather and the visitors wait for the morning");

        season.setRhythm(Rhythm.SEASON);
        assertFalse(season.isNight());
        assertEquals(0, season.getSpeed());
        assertEquals(0, season.getMinute() % 60, "Only the hours are told when the days fly by");
        season.setRhythm(Rhythm.DAY);
        season.setSpeed(3);
        while (season.isNight())
        {
            season.update(STEP, false);
        }
        assertEquals(first.plus(1), season.getDate());
        assertEquals(first.plus(1), season.getClockDate());
    }

    /**
     * Test that a neighbor is bought once, with money that is there, and that both resorts then live together: each has
     * its visitors, its lifts and its town, and they share the days and the money.
     */
    @Test
    void testBuy()
    {
        final Neighbor neighbor = map.getNeighbors().get(0);
        final PisteMap beside = map.createNeighbor(neighbor);
        final Season other = season.prepare(beside.getTerrain(), beside.getEditor(), neighbor.share());
        final long price = other.getPrice();
        assertTrue(price > 1_000_000);
        assertFalse(season.isOwned(other));
        final int borrowed = borrow(price);
        final long cash = season.getBudget().getCash();
        assertTrue(season.buy(other), "Price " + price + " with " + cash + " and loans: " + borrowed);
        assertTrue(season.isOwned(other));
        assertEquals(cash - price, season.getBudget().getCash());
        assertEquals(price, season.getBudget().getCurrent().get(Entry.RESORTS));
        assertFalse(season.buy(other), "It is already bought");

        run(season);
        assertEquals(season.getDate(), other.getDate());
        assertEquals(Notice.WINTER_STARTS, other.getNotice());
        run(season);
        assertEquals(Notice.WINTER_ENDS, other.getNotice());
        assertTrue(season.getReport().getAttendance().getPeople() > 0);
        assertTrue(other.getReport().getAttendance().getPeople() > 0);
        assertTrue(other.getReport().getOpenDays() > 0);
        assertEquals(season.getBudget().getCash(), other.getBudget().getCash());
        assertEquals(season.getReport().getAccounts(), other.getReport().getAccounts());
    }

    /**
     * Borrow what is missing.
     * 
     * @param price The price to pay, in Flakes.
     * @return The number of loans.
     */
    private int borrow(long price)
    {
        int count = 0;
        while (season.getBudget().getCash() < price && season.getBudget().getTreasury().canBorrow())
        {
            season.getBudget().getTreasury().borrow();
            count++;
        }
        return count;
    }
}
