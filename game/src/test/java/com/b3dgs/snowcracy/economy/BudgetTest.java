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
package com.b3dgs.snowcracy.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.operation.Automation;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.LiftDraft;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.Problem;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.ResortEditor;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.terrain.Exposure;

/**
 * Test {@link Budget}, with {@link Prices} and {@link Income}.
 */
final class BudgetTest
{
    /** More steps than a stop needs. */
    private static final int LIMIT = 1_000_000;

    /** The prices of the game. */
    private final Prices prices = Prices.load(Game.createResources());

    /**
     * Create the test.
     */
    BudgetTest()
    {
        super();
    }

    /**
     * Let the time run until it stops by itself.
     * 
     * @param season The days.
     */
    private static void run(Season season)
    {
        season.setSpeed(2);
        for (int i = 0; i < LIMIT && !season.isPaused(); i++)
        {
            TestArea.pass(season);
        }
        assertTrue(season.isPaused(), "The time never stops");
    }

    /**
     * Draw a lift from the town.
     * 
     * @param editor The resort.
     * @param length Its length, in meters.
     * @param type Its type.
     * @return The lift.
     */
    private static LiftDraft draft(ResortEditor editor, double length, LiftType type)
    {
        final GroundPoint town = editor.getResort().stations().get(0).getPoint();
        return editor.draftLift(List.of(town, new GroundPoint(town.x(), town.y() + length)), type);
    }

    /**
     * Test that the price of the lifts follows what is open, and that small budgets pay less.
     */
    @Test
    void testPass()
    {
        final Income income = new Income(10, 60, 20, 0.5, 0.1);
        assertEquals(0, income.getPass(0));
        assertEquals(35, income.getPass(20));
        assertTrue(income.getPass(1000) <= 60);
        assertEquals(35, income.getPaid(35, 100));
        assertEquals(20, income.getPaid(35, 40));
        assertEquals(5, income.getShops(50, 1), 1e-9);
        assertEquals(2, income.getShops(50, 0), 1e-9);
    }

    /**
     * Test that a resort in the sun is worth less than one in the shade, still less behind the ridge, and that a merger
     * then asks for less too.
     */
    @Test
    void testWorth()
    {
        final WorthRules worth = new WorthRules(1, 0.9, 0.5, 0.8, 0.7);
        assertEquals(1, worth.getBeside(Exposure.NORTH));
        assertEquals(0.9, worth.getBeside(Exposure.EAST));
        assertEquals(0.5, worth.getBeside(Exposure.SOUTH));
        assertEquals(0.56, worth.getBehind(Exposure.WEST), 1e-9);

        final MergerRules merger = new MergerRules(70, 0.15);
        assertEquals(merger, merger.scale(1));
        assertEquals(new MergerRules(70, 0.08), merger.scale(0.56));
    }

    /**
     * Test that a day of equipment has a price for skis and another one for a snowboard, less for small budgets.
     */
    @Test
    void testRental()
    {
        final RentalRules rental = new RentalRules(20, 30, 0.5, 0.4);
        assertEquals(0, rental.getPaid(0, 0, 100));
        assertEquals(90, rental.getPaid(3, 1, 100));
        assertEquals(40, rental.getPaid(3, 1, 20));
    }

    /**
     * Test the price of the lessons, by age, and never more than a part of what is left to pay.
     */
    @Test
    void testLessons()
    {
        final LessonRules lesson = new LessonRules(38, 45, 0.5, 0.25);
        assertEquals(0, lesson.getPaid(0, 0, 100));
        assertEquals(121, lesson.getPaid(2, 1, 100));
        assertEquals(60, lesson.getPaid(2, 1, 40));
    }

    /**
     * Test that what is planned is set aside, given back when it is removed or undone, and paid once built.
     */
    @Test
    void testPlan()
    {
        final PisteMap map = TestArea.create(Start.EMPTY);
        final ResortEditor editor = map.getEditor();
        final Season season = TestArea.createSeason(map, false);
        final Budget budget = season.getBudget();
        final long start = budget.getCash();
        assertEquals(Math.round(prices.budget().empty()), start);
        assertEquals(0, budget.getPlanned(editor.getResort()));

        editor.add(draft(editor, 1200, LiftType.CHAIR_2));
        final Lift lift = editor.getResort().lifts().get(0);
        final long cost = prices.getCost(lift);
        assertTrue(cost > 0);
        assertEquals(cost, budget.getPlanned(editor.getResort()));
        assertEquals(start, budget.getCash());
        editor.undo();
        assertEquals(0, budget.getPlanned(editor.getResort()));

        editor.add(draft(editor, 1200, LiftType.CHAIR_2));
        season.refresh();
        run(season);
        assertEquals(cost, budget.getCurrent().get(Entry.WORKS));
        assertEquals(0, budget.getPlanned(editor.getResort()));
        assertEquals(start + budget.getCurrent().getResult(), budget.getCash());
        assertEquals(0, budget.getCurrent().getIncome());
    }

    /**
     * Test that what costs more than the money cannot be planned, but that a plan can always get cheaper.
     */
    @Test
    void testRefused()
    {
        final ResortEditor editor = TestArea.create(Start.EMPTY).getEditor();
        editor.add(draft(editor, 1200, LiftType.CHAIR_4));
        editor.setPurse((plan, next) -> next.lifts().isEmpty());
        assertEquals(Problem.MONEY, editor.redraftLift(0, LiftType.CHAIR_3).problem());
        editor.undo();
        assertEquals(Problem.MONEY, draft(editor, 1200, LiftType.CHAIR_4).problem());

        final PisteMap map = TestArea.create(Start.DEVELOPED);
        final Budget budget = TestArea.createSeason(map, false).getBudget();
        final Resort all = map.getEditor().getResort();
        assertTrue(budget.getPlanned(all) > budget.getCash());
        map.getEditor().removeLift(0);
        final Resort fewer = map.getEditor().getResort();
        assertTrue(budget.isAffordable(all, fewer));
        assertEquals(budget.getPlanned(all) <= budget.getCash(), budget.isAffordable(fewer, all));
    }

    /**
     * Test a year of a resort already built: the visitors pay, the resort costs, and the accounts match the money.
     */
    @Test
    void testYear()
    {
        final Season season = TestArea.createSeason(TestArea.create(Start.DEVELOPED), true);
        final Budget budget = season.getBudget();
        final long start = budget.getCash();
        assertEquals(Math.round(prices.budget().developed()), start);
        assertNull(budget.getLast());
        run(season);
        run(season);

        final Ledger year = budget.getLast();
        assertTrue(year.get(Entry.RENTALS) > 0);
        assertTrue(year.get(Entry.RENTALS) < year.get(Entry.SHOPS));
        assertTrue(year.get(Entry.LESSONS) > 0);
        assertTrue(year.get(Entry.LESSONS) < year.get(Entry.SHOPS));
        assertSame(year, season.getReport().getAccounts());
        assertEquals(start + year.getResult(), budget.getCash());
        assertEquals(0, budget.getCurrent().getCosts());
        assertEquals(0, year.get(Entry.WORKS));
        final List<Entry> daily = List.of(Entry.PASSES, Entry.SHOPS, Entry.LIFTS, Entry.RUNS, Entry.UPKEEP, Entry.OFFICES);
        for (final Entry entry : daily)
        {
            assertTrue(year.get(entry) > 0, entry.name());
        }
        assertTrue(year.getResult() > 0, () -> "Result: " + year.getResult());
    }

    /**
     * Test that the bank lends up to its limit, that the loan costs interest and ends, and that the accounts match.
     */
    @Test
    void testLoan()
    {
        final PisteMap map = TestArea.create(Start.EMPTY);
        final Season season = TestArea.createSeason(map, false);
        final Budget budget = season.getBudget();
        final Loan loan = budget.getLoan();
        final long start = budget.getCash();
        assertFalse(budget.getTreasury().canRepay());
        budget.getTreasury().repay();
        assertEquals(start, budget.getCash());

        while (budget.getTreasury().canBorrow())
        {
            budget.getTreasury().borrow();
        }
        final long borrowed = loan.getOwed();
        assertEquals(budget.getTreasury().getCredit(), borrowed);
        budget.getTreasury().borrow();
        assertEquals(borrowed, loan.getOwed());
        assertEquals(start + borrowed, budget.getCash());

        run(season);
        final Ledger ledger = budget.getCurrent();
        assertTrue(ledger.get(Entry.INTEREST) > 0);
        assertEquals(borrowed - ledger.get(Entry.REPAID), loan.getOwed());
        assertEquals(start + ledger.getResult(), budget.getCash());
        assertEquals(loan.getDay(), loan.getInterest() + loan.getPart());

        while (budget.getTreasury().canRepay())
        {
            budget.getTreasury().repay();
        }
        assertEquals(0, loan.getOwed());
        assertEquals(0, loan.getDay());
    }

    /**
     * Test that a loan is paid back after its years.
     */
    @Test
    void testLoanEnd()
    {
        final LoanRules rules = new LoanRules(1000, 5000, 0.5, 0.05, 2, 100);
        final Loan loan = new Loan(rules);
        assertEquals(6000, loan.getMost(2000));
        loan.add(1000);
        loan.add(500);
        int days = 0;
        while (loan.getOwed() > 0)
        {
            loan.remove(loan.getPart());
            days++;
        }
        assertTrue(days <= 730 && days > 365, "Days: " + days);
    }

    /**
     * Test that the player starts from the price of the game, and changes it for the next day.
     */
    @Test
    void testFare()
    {
        final PisteMap map = TestArea.create(Start.DEVELOPED);
        final Resort resort = map.getEditor().getResort();
        final Season season = TestArea.createSeason(map, true);
        final Budget budget = season.getBudget();
        run(season);
        season.togglePause();
        for (int i = 0; i < LIMIT && season.getOperation().countRuns() == 0; i++)
        {
            TestArea.pass(season);
        }
        final int usual = budget.getPass(season.getOperation(), resort);
        assertTrue(usual > 0);
        season.toggle(Automation.PRICE);
        assertEquals(usual, budget.getPass(season.getOperation(), resort));
        budget.changeFare(5);
        assertEquals(usual + 10, budget.getFare());
        assertEquals(usual, budget.getPass(season.getOperation(), resort), "The visitors of today know the price");

        final GameDate today = season.getDate();
        while (season.getDate().equals(today))
        {
            TestArea.pass(season);
        }
        assertEquals(season.getOperation().countRuns() == 0 ? 0 : usual + 10,
                     budget.getPass(season.getOperation(), resort));
        budget.changeFare(-1000);
        assertTrue(budget.getFare() > 0);
        budget.changeFare(1000);
        assertEquals(prices.budget().fare().highest(), budget.getFare());
        season.toggle(Automation.PRICE);
        assertEquals(budget.getUsualPass(season.getOperation(), resort),
                     budget.getPass(season.getOperation(), resort));
    }
}
