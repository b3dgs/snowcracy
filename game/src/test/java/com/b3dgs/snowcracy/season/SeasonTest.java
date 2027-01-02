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

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.calendar.Pace;
import com.b3dgs.snowcracy.construction.Progress;
import com.b3dgs.snowcracy.economy.Budget;
import com.b3dgs.snowcracy.economy.Entry;
import com.b3dgs.snowcracy.economy.Ledger;
import com.b3dgs.snowcracy.economy.MergerRules;
import com.b3dgs.snowcracy.link.LinkPlan;
import com.b3dgs.snowcracy.map.Neighbor;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.operation.Status;
import com.b3dgs.snowcracy.operation.Works;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.ResortEditor;
import com.b3dgs.snowcracy.resort.Station;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.snowpark.Feature;
import com.b3dgs.snowcracy.snowpark.Fixture;
import com.b3dgs.snowcracy.snowpark.ParkStatus;
import com.b3dgs.snowcracy.snowpark.TestPark;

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
            TestArea.pass(days);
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
        assertEquals(season.getRules().calendar().start(), first);
        assertEquals(Notice.START, season.getNotice());
        assertEquals(season.getDate().number(), season.getTime(), "Nothing of the day is passed");
        season.update(1000, false);
        assertEquals(first, season.getDate());

        season.togglePause();
        assertNull(season.getNotice());
        assertEquals(Pace.NORMAL, season.getSpeed());
        season.update(60, false);
        assertEquals(10 * 60.0, season.getMinute(), 1.0, "An hour in a minute");
        season.setSpeed(Pace.FAST);
        season.update(24, false);
        assertEquals(first.plus(1), season.getDate());
        season.setSpeed(99);
        assertEquals(Pace.COUNT - 1, season.getSpeed());
        season.togglePause();
        season.update(10, false);
        assertEquals(first.plus(1), season.getDate());
    }

    /**
     * Test that the days fly by at the two last speeds, without any hour nor night, and that their hours are lived again
     * from a morning.
     */
    @Test
    void testFlying()
    {
        final GameDate first = season.getDate();
        season.setSpeed(Pace.FLYING);
        pass(1);
        assertTrue(season.isFlying());
        assertEquals(7.0, season.getTime() - first.number(), 0.2, "A week in a second");
        assertTrue(season.getMinute() < 0, "No hour can be read");
        assertEquals(0, season.getHaste(), "Nobody can be seen");
        final int revision = season.getRevision();
        pass(1);
        assertTrue(season.getRevision() - revision <= 5, "The figures do not flicker");

        final GameDate date = season.getDate();
        season.update(0.5 / 7, false);
        season.togglePause();
        assertFalse(season.isFlying());
        assertEquals(9 * 60, season.getMinute());
        assertTrue(season.getDate().number() - date.number() <= 1);
        season.togglePause();
        season.update(STEP, false);
        season.setSpeed(Pace.NORMAL);
        assertFalse(season.isFlying());
        assertEquals(9 * 60.0, season.getMinute(), 200.0, "The same morning");

        season.setSpeed(Pace.COUNT - 1);
        final double before = season.getTime();
        season.update(STEP, true);
        assertFalse(season.isFlying(), "The player needs time to place something");
        assertEquals(1.0 / 24 / 60 * STEP, season.getTime() - before, 1e-6);
    }

    /**
     * Let time pass in steps, until it stops by itself.
     * 
     * @param seconds The time, in seconds.
     */
    private void pass(double seconds)
    {
        for (int i = 0; i < seconds / STEP && !season.isPaused(); i++)
        {
            season.update(STEP, false);
        }
    }

    /**
     * Test that a month passes in a second at the last speed, and that the time stops when the first runs of a winter
     * open, once, but not when the hours are lived.
     */
    @Test
    void testFirstRuns()
    {
        season.setSpeed(Pace.COUNT - 1);
        pass(1);
        assertEquals(Notice.WINTER_STARTS, season.getNotice(), "Less than a month after the start");
        boolean told = season.getOperation().countRuns() > 0;
        int count = 0;
        season.togglePause();
        while (season.isWinter())
        {
            pass(10);
            if (season.getNotice() == Notice.FIRST_RUNS)
            {
                assertTrue(season.getOperation().countRuns() > 0);
                assertFalse(told);
                told = true;
                count++;
            }
            if (season.isWinter())
            {
                season.togglePause();
            }
        }
        assertTrue(told);
        assertTrue(count <= 1);

        final Season slow = TestArea.createSeason(TestArea.create(Start.DEVELOPED), true);
        slow.setSpeed(Pace.FLYING);
        while (!slow.isWinter())
        {
            slow.update(STEP, false);
        }
        slow.setSpeed(Pace.FAST);
        while (slow.getOperation().countRuns() == 0)
        {
            slow.update(0.5, false);
            assertFalse(slow.isPaused());
        }
    }

    /**
     * Test a whole year: the start of the winter, its end with its report, then the next one.
     */
    @Test
    void testYear()
    {
        run(season);
        assertEquals(Notice.WINTER_STARTS, season.getNotice());
        assertTrue(season.getRules().calendar().winter().isStart(season.getDate()));
        assertTrue(season.isWinter());

        final double winter = run(season);
        assertEquals(Notice.WINTER_ENDS, season.getNotice());
        assertFalse(season.isWinter());
        final WinterReport report = season.getReport();
        assertEquals(146, report.getDays());
        assertTrue(report.getOpenDays() > 30, () -> report.getOpenDays() + " open days");
        assertTrue(report.getTopDepth() > report.getTownDepth());
        assertTrue(winter < 30, () -> winter + " s at a week in a second");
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
        assertEquals(TestArea.TERRAIN.getBase() + TestArea.TERRAIN.getRise(), days.getSites().top().altitude());
        area.getEditor().add(area.getEditor().draftLift(List.of(town, new GroundPoint(town.x(), town.y() + 1500)), null));
        final int revision = days.getRevision();
        days.refresh();
        assertNotEquals(revision, days.getRevision());
        assertEquals(Status.PLANNED, days.getOperation().getLift(0));
        assertTrue(days.isLiftRemovable(0));
        assertTrue(days.getSites().top().altitude() > days.getSites().town().altitude());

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
     * Test that a lift takes days to build, is paid once it is finished, and that the works go on in winter.
     */
    @Test
    void testWorks()
    {
        final PisteMap area = TestArea.create(Start.EMPTY);
        final Season days = TestArea.createSeason(area, false);
        final ResortEditor editor = area.getEditor();
        final GroundPoint town = editor.getResort().stations().get(0).getPoint();
        days.togglePause();
        while (days.getRules().calendar().works().contains(days.getDate().plus(3)))
        {
            pass(days);
        }
        editor.add(editor.draftLift(List.of(town, new GroundPoint(town.x(), town.y() + 1000)), LiftType.CHAIR_2));
        days.refresh();
        final Works works = days.getOperation().getWorks();
        final int needed = works.getProgress(editor.getResort(), editor.getResort().lifts().get(0)).days();
        assertTrue(needed > 3);
        final long cost = days.getBudget().getWorks(editor.getResort());
        pass(days);
        assertEquals(new Progress(1, needed),
                     works.getProgress(editor.getResort(), editor.getResort().lifts().get(0)));
        assertTrue(editor.isUndoable(), "The works can be given up until they are finished");
        assertEquals(0, days.getBudget().getCurrent().get(Entry.WORKS));
        for (int i = 1; i < needed; i++)
        {
            assertEquals(Status.PLANNED, days.getOperation().getLift(0));
            pass(days);
        }
        assertTrue(days.isWinter());
        assertNotEquals(Status.PLANNED, days.getOperation().getLift(0));
        assertEquals(cost, days.getBudget().getCurrent().get(Entry.WORKS));
        assertFalse(editor.isUndoable());
        assertFalse(days.isLiftRemovable(0));
    }

    /**
     * Let a day pass.
     * 
     * @param days The days.
     */
    private static void pass(Season days)
    {
        final GameDate date = days.getDate();
        days.setSpeed(Pace.FLYING);
        if (days.isPaused())
        {
            days.togglePause();
        }
        while (days.getDate().equals(date))
        {
            TestArea.pass(days);
        }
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
     * Test a day lived from hour to hour: as long by night as by day, the lifts closed in the night then nobody left on the
     * runs, the next date after midnight, and the weather that stays until the morning.
     */
    @Test
    void testDay()
    {
        final GameDate first = season.getDate();
        assertEquals(9 * 60, season.getMinute());
        season.setSpeed(Pace.FAST);
        assertFalse(season.isNight());
        int revision = season.getRevision();
        double seconds = 0;
        while (!season.isNight())
        {
            season.update(STEP, false);
            seconds += STEP;
        }
        assertEquals(8, seconds, 0.1);
        assertEquals(17 * 60.0, season.getMinute(), 2.0);
        assertFalse(season.isDeserted(), "The last skiers go down");
        assertTrue(season.getRevision() > revision, "It is shown");
        assertEquals(first, season.getClockDate());

        revision = season.getRevision();
        while (season.getClockDate().equals(first))
        {
            season.update(STEP, false);
            seconds += STEP;
        }
        assertEquals(15, seconds, 0.1);
        assertEquals(0.0, season.getMinute(), 2.0);
        assertTrue(season.getRevision() > revision);
        assertTrue(season.isNight());
        assertTrue(season.isDeserted());
        assertEquals(first, season.getDate(), "The weather and the visitors wait for the morning");

        while (season.isNight())
        {
            season.update(STEP, false);
            seconds += STEP;
        }
        assertEquals(24, seconds, 0.1, "The night is not skipped");
        assertEquals(first.plus(1), season.getDate());
        assertEquals(first.plus(1), season.getClockDate());
    }

    /**
     * Let the days pass until they stop for something else than the debt, as there was just enough money.
     */
    private void runPastDebt()
    {
        run(season);
        while (season.getNotice() == Notice.DEBT)
        {
            run(season);
        }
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
        final long price = other.getBudget().getPrice();
        assertTrue(price > 1_000_000);
        assertFalse(season.isOwned(other));
        final int borrowed = borrow(price);
        final long cash = season.getBudget().getCash();
        assertTrue(season.buy(other), "Price " + price + " with " + cash + " and loans: " + borrowed);
        assertTrue(season.isOwned(other));
        assertEquals(cash - price, season.getBudget().getCash());
        assertEquals(price, season.getBudget().getCurrent().get(Entry.RESORTS));
        assertFalse(season.buy(other), "It is already bought");

        runPastDebt();
        assertEquals(season.getDate(), other.getDate());
        assertEquals(Notice.WINTER_STARTS, other.getNotice());
        runPastDebt();
        assertEquals(Notice.WINTER_ENDS, other.getNotice());
        assertTrue(season.getReport().getAttendance().getPeople() > 0);
        assertTrue(other.getReport().getAttendance().getPeople() > 0);
        assertTrue(other.getReport().getOpenDays() > 0);
        assertEquals(season.getBudget().getCash(), other.getBudget().getCash());
        assertEquals(season.getReport().getAccounts(), other.getReport().getAccounts());
    }

    /**
     * Test that the resort behind the ridge asks for less than one beside the first resort: its price and what its
     * owners keep follow what its side and its runs bring.
     */
    @Test
    void testWorth()
    {
        final Neighbor beside = map.getNeighbors().get(0);
        final Neighbor behind = map.getNeighbors().get(map.getNeighbors().size() - 1);
        final PisteMap side = map.createNeighbor(beside);
        final PisteMap ridge = map.createNeighbor(behind);
        final Budget first = season.prepare(side.getTerrain(), side.getEditor(), beside.share()).getBudget();
        final Budget last = season.prepare(ridge.getTerrain(), ridge.getEditor(), behind.share()).getBudget();
        final MergerRules usual = season.getRules().prices().budget().merger();
        assertEquals(usual, first.getMerger());
        assertEquals(usual.reputation(), last.getMerger().reputation());
        assertEquals(0.08, last.getMerger().share(), 1e-9);

        final Works works = season.getOperation().getWorks();
        final Budget whole = first.create(works, 1);
        final Budget half = first.create(works, 0.5);
        whole.setPlan(map.getEditor()::getResort);
        half.setPlan(map.getEditor()::getResort);
        assertEquals(0, whole.getPrice() - 2 * half.getPrice(), 1000.0);
        assertTrue(half.getPrice() > 1_000_000);
    }

    /**
     * Test that a neighbor merges for nothing with a resort that is known well enough, and that its owners then keep
     * their share of what it earns, in a saved game too.
     */
    @Test
    void testMerge()
    {
        final Neighbor neighbor = map.getNeighbors().get(0);
        final PisteMap beside = map.createNeighbor(neighbor);
        final Season other = season.prepare(beside.getTerrain(), beside.getEditor(), neighbor.share());
        final MergerRules rules = other.getBudget().getMerger();
        assertTrue(season.getVisitors().getFame() < rules.reputation());
        assertFalse(season.merge(other), "Nobody knows the resort yet");
        assertFalse(season.isOwned(other));
        for (int i = 0; i < 20 && season.getVisitors().getFame() < rules.reputation(); i++)
        {
            run(season);
        }
        final long cash = season.getBudget().getCash();
        assertTrue(season.merge(other), "Reputation " + season.getVisitors().getFame());
        assertTrue(season.isOwned(other));
        assertFalse(season.merge(other), "It is already merged");
        assertEquals(cash, season.getBudget().getCash());

        while (season.isWinter())
        {
            run(season);
        }
        run(season);
        run(season);
        final Ledger accounts = season.getBudget().getLast();
        final long earned = accounts.get(Entry.PASSES) + accounts.get(Entry.SHOPS) + accounts.get(Entry.RENTS);
        final long kept = accounts.get(Entry.PARTNERS);
        assertTrue(kept > 0);
        assertTrue(kept < rules.share() * earned, "Only what the resort merged earns is shared");
        final StateWriter writer = new StateWriter();
        other.getBudget().write(writer);
        assertTrue(new StateReader(new JsonReader().read(writer.end(), "test").asObject()).getBoolean("merged", false));
    }

    /**
     * Test that a cable car links two resorts: it is paid and built with the works of the winter, it runs when skiers can
     * reach it on both sides, the pass then opens the runs of both, and it is in the saved game.
     */
    @Test
    void testLink()
    {
        final Neighbor behind = map.getNeighbors().get(map.getNeighbors().size() - 1);
        final PisteMap beside = map.createNeighbor(behind);
        final Season other = season.prepare(beside.getTerrain(), beside.getEditor(), behind.share());
        season.join(other);
        assertNull(season.getLink(), "The first resort has no link of its own");
        final ResortLink link = other.getLink();
        final LinkPlan offer = link.getOffer();
        assertTrue(offer.isBent(), "It goes over the ridge");
        assertTrue(map.getEditor().getResort().hasStation(offer.getStart()));
        assertTrue(beside.getEditor().getResort().hasStation(offer.end()));
        final long price = link.getPrice(offer);
        borrow(price);
        final long free = other.getFree();
        assertTrue(link.isPossible(), "Price " + price + " with " + free);

        link.toggle();
        assertTrue(link.isPlanned());
        assertEquals(free - price, other.getFree());
        assertEquals(free - price, season.getFree(), "The money is the same in both");
        link.toggle();
        assertEquals(LinkStatus.NONE, link.getStatus());
        assertEquals(free, other.getFree());
        link.toggle();
        run(season);
        assertEquals(price, link.getValue());
        assertEquals(0, link.getPlanned());
        while (!season.isWinter())
        {
            // The bank tells that the money is short once the works are paid.
            run(season);
            season.togglePause();
        }

        final int running = countLinked(link, other);
        assertTrue(running > 0);
        assertEquals(LinkStatus.SEASON, link.getStatus());

        final StateWriter writer = new StateWriter();
        other.write(writer);
        final PisteMap same = map.createNeighbor(behind);
        final Season read = season.prepare(same.getTerrain(), same.getEditor(), behind.share());
        season.join(read);
        read.read(new StateReader(new JsonReader().read(writer.end(), "test").asObject()));
        assertEquals(offer, read.getLink().getPlan());
        assertEquals(price, read.getLink().getValue());
        assertEquals(LinkStatus.SEASON, read.getLink().getStatus());
    }

    /**
     * Test that a free mountain costs the right to build there, and that a cable links it once the player built lifts
     * and runs.
     */
    @Test
    void testFree()
    {
        final Neighbor behind = map.getNeighbors().get(map.getNeighbors().size() - 1);
        final Neighbor free = new Neighbor(behind.side(), false, behind.settings(), behind.name(), 0);
        final PisteMap beside = map.createNeighbor(free);
        final Season other = season.prepare(beside.getTerrain(), beside.getEditor(), free.share());
        final long price = other.getBudget().getPrice();
        assertEquals(Math.round(season.getRules().prices().budget().concession()), price);
        borrow(price);
        final long money = season.getFree();
        assertTrue(season.buy(other));
        assertEquals(money - price, season.getFree());
        assertEquals(price, season.getBudget().getCurrent().get(Entry.RESORTS));
        assertNull(other.getLink().getOffer(), "No station yet");
        run(season);
        assertEquals(0, other.getVisitors().getSummary().getPeople(), "Nobody comes without lifts");
    }

    /**
     * Test that lifts that arrive at the same place need no cable: a path is enough, far cheaper.
     */
    @Test
    void testPath()
    {
        final Neighbor behind = map.getNeighbors().get(map.getNeighbors().size() - 1);
        final PisteMap beside = map.createNeighbor(behind);
        final Season other = season.prepare(beside.getTerrain(), beside.getEditor(), behind.share());
        season.join(other);
        final ResortLink link = other.getLink();
        final LinkPlan offer = link.getOffer();
        final Station top = offer.stations().get(1);
        final LinkPlan path = new LinkPlan(List.of(top, top, top), offer.end(), LiftType.GONDOLA);

        assertFalse(offer.isPath());
        assertTrue(path.isPath());
        assertTrue(link.getPrice(path) > 0);
        assertTrue(link.getPrice(path) < link.getPrice(offer) / 20);
    }

    /**
     * Let a winter pass and check the price of the pass while a cable car runs.
     * 
     * @param link The cable car.
     * @param other The neighbor.
     * @return The number of steps when it runs.
     */
    private int countLinked(ResortLink link, Season other)
    {
        final Budget budget = season.getBudget();
        int running = 0;
        season.setSpeed(2);
        while (!season.isPaused())
        {
            TestArea.pass(season);
            if (link.isRunning())
            {
                running++;
                final double all = budget.getOpen(season.getOperation())
                                   + other.getBudget().getOpen(other.getOperation());
                assertEquals(budget.getPrices().budget().income().getPass(all),
                             budget.getUsualPass(season.getOperation(), map.getEditor().getResort()));
            }
        }
        return running;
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

    /**
     * Test that the snowpark is paid and shaped in the next night, in the works season and in winter.
     */
    @Test
    void testPark()
    {
        final ResortEditor editor = map.getEditor();
        final long before = season.getBudget().getPlanned(editor.getResort());
        TestPark.fill(season.getPark().getEditor(), editor.getResort());
        season.refresh();
        final long price = season.getPark().getEditor().getPlanned();
        assertTrue(price > 0);
        assertEquals(before + price, season.getBudget().getPlanned(editor.getResort()));
        assertEquals(ParkStatus.PLANNED, season.getPark().getToday().getStatus());
        final long cash = season.getBudget().getCash();
        season.setSpeed(Pace.FAST);
        season.update(season.getRules().calendar().pace().fastSeconds() * 1.01, false);
        assertEquals(0, season.getPark().getEditor().getPlanned());
        assertTrue(season.getPark().getEditor().isShaped());
        assertTrue(season.getBudget().getCash() <= cash - price);

        season.setSpeed(Pace.FLYING);
        while (!season.isWinter())
        {
            if (season.isPaused())
            {
                season.togglePause();
            }
            TestArea.pass(season);
        }
        final Fixture box = new Fixture(Feature.BOX, 33, 8);
        assertTrue(season.getPark().getEditor().add(box));
        season.refresh();
        assertFalse(season.getPark().getEditor().isBuilt(box));
        final int day = season.getDate().number();
        while (season.getDate().number() == day)
        {
            if (season.isPaused())
            {
                season.togglePause();
            }
            TestArea.pass(season);
        }
        assertTrue(season.getPark().getEditor().isBuilt(box));
    }
}
