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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.difficulty.Weight;
import com.b3dgs.snowcracy.economy.Entry;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.operation.Automation;
import com.b3dgs.snowcracy.operation.Status;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.staff.Staff;
import com.b3dgs.snowcracy.staff.Trade;

/**
 * Test the people hired in the days of a {@link Season}.
 */
final class SeasonStaffTest
{
    /** A part of a day at the highest speed, in seconds. */
    private static final double STEP = 0.4;
    /** Every winter but the first one has few workers. */
    private static final Difficulty HARD = new Difficulty(Map.of(Weight.HIRING, 300, Weight.EVENTS, 0));

    /** The area with a resort. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** The resort. */
    private final Resort resort = map.getEditor().getResort();
    /** Its days. */
    private final Season season = new Season(SeasonRules.load(Game.createResources()).weigh(HARD),
                                             map.getTerrain(),
                                             map.getEditor(),
                                             1);
    /** The people hired. */
    private final Staff staff = season.getStaff();

    /**
     * Create the test.
     */
    SeasonStaffTest()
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
     * Test that the people are paid each day of the winter, whatever is open, and only then.
     */
    @Test
    void testWages()
    {
        assertTrue(staff.getNeeded(Trade.CREW) > 0);
        run();
        assertEquals(0, season.getBudget().getCurrent().get(Entry.STAFF));
        final long wages = staff.getWages();
        assertTrue(wages > 0);
        run();
        final int days = season.getRules().calendar().winter().getLength();
        assertEquals(days * wages, season.getBudget().getLast().get(Entry.STAFF));
        // Everybody is hired, but some are sick now and then.
        assertTrue(season.getReport().getUnstaffedDays() < days / 10);
        assertFalse(season.isWinter());
        assertTrue(staff.isScarce(), "The next winter is known");
    }

    /**
     * Test that few workers close lifts, that the report tells it, and that the player gets more of them for the next
     * day with a higher pay.
     */
    @Test
    void testScarce()
    {
        // The pay is the least one, so that some are missing in every bad winter.
        season.toggle(Automation.HIRING);
        run();
        run();
        staff.changePay(-100);
        run();
        assertTrue(staff.getMissing(Trade.CREW) > 0);
        season.setSpeed(2);
        while (season.getOperation().countUnstaffed() == 0)
        {
            season.update(STEP, true);
        }
        final int closed = season.getOperation().countUnstaffed();
        int found = 0;
        for (int i = 0; i < resort.lifts().size(); i++)
        {
            found += season.getOperation().getLift(i) == Status.STAFF ? 1 : 0;
        }
        assertEquals(closed, found);
        assertTrue(season.getReport().getUnstaffedDays() >= closed);

        final int missing = staff.getMissing(Trade.CREW);
        staff.changePay(100);
        season.refresh();
        assertEquals(missing, staff.getMissing(Trade.CREW));
        final int today = season.getDate().number();
        while (season.getDate().number() == today)
        {
            season.update(STEP, true);
        }
        assertTrue(staff.getMissing(Trade.CREW) < missing);
    }
}
