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

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.economy.Entry;
import com.b3dgs.snowcracy.maintenance.Maintenance;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.operation.Automation;
import com.b3dgs.snowcracy.operation.Status;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.Problem;
import com.b3dgs.snowcracy.resort.Resort;

/**
 * Test the breakdowns and the overhauls of the lifts in the days of a {@link Season}.
 */
final class LiftRepairTest
{
    /** A part of a day at the highest speed, in seconds. */
    private static final double STEP = 0.4;

    /** The area with a resort. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** The resort. */
    private final Resort resort = map.getEditor().getResort();
    /** Its days. */
    private final Season season = TestArea.createSeason(map, true);
    /** The state of its lifts. */
    private final Maintenance maintenance = season.getOperation().getMaintenance();

    /**
     * Create the test.
     */
    LiftRepairTest()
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
     * Use all the lifts until each one needs its overhaul.
     */
    private void wear()
    {
        while (!resort.lifts().stream().allMatch(lift -> maintenance.isDue(resort, lift)))
        {
            maintenance.pass(resort, index -> true, index -> 1);
        }
        season.refresh();
    }

    /**
     * Get the price of the overhaul of a lift.
     * 
     * @param lift The lift.
     * @return The price.
     */
    private long getCost(Lift lift)
    {
        return season.getBudget().getPrices().getOverhaulCost(lift);
    }

    /**
     * Test that a lift that breaks down closes for its days of repair, which are paid and told in the report.
     */
    @Test
    void testBreakdown()
    {
        run();
        season.setSpeed(2);
        int broken = 0;
        while (!season.isPaused())
        {
            final long before = season.getBudget().getCurrent().get(Entry.REPAIRS);
            final int breakdowns = season.getReport().getBreakdowns();
            season.update(STEP, true);
            if (season.isWinter() && season.getReport().getBreakdowns() > breakdowns)
            {
                assertTrue(season.getBudget().getCurrent().get(Entry.REPAIRS) > before);
            }
            for (int i = 0; season.isWinter() && i < resort.lifts().size(); i++)
            {
                final boolean closed = season.getOperation().getLift(i) == Status.BROKEN;
                assertEquals(season.getOperation().getRepair(i) > 0, closed);
                broken += closed ? 1 : 0;
            }
        }
        assertTrue(broken > 0);
        assertTrue(season.getReport().getBreakdowns() > 0);
        assertTrue(season.getReport().getRepairDays() >= season.getReport().getBreakdowns());
    }

    /**
     * Test that the lifts that need it are overhauled by themselves with the works, and that it is set aside then paid.
     */
    @Test
    void testOverhaul()
    {
        assertEquals(0, season.getBudget().getPlanned(resort));
        wear();
        final long cost = resort.lifts().stream().mapToLong(this::getCost).sum();
        assertTrue(cost > 0);
        assertEquals(cost, season.getBudget().getPlanned(resort));

        run();
        assertEquals(cost, season.getBudget().getCurrent().get(Entry.REPAIRS));
        assertEquals(0, season.getBudget().getCurrent().get(Entry.WORKS));
        assertEquals(0, season.getBudget().getPlanned(resort));
        assertTrue(resort.lifts().stream().allMatch(lift -> maintenance.getUsed(resort, lift) == 0));
    }

    /**
     * Test that the player who decides overhauls only the lifts asked, once.
     */
    @Test
    void testManual()
    {
        season.toggle(Automation.OVERHAUL);
        wear();
        assertEquals(0, season.getBudget().getPlanned(resort));
        final Lift lift = resort.lifts().get(1);
        season.getOperation().getOrders().toggleOverhaul(resort, lift);
        assertTrue(season.getOperation().isOverhauled(resort, lift));
        assertEquals(getCost(lift), season.getBudget().getPlanned(resort));

        run();
        assertEquals(0, maintenance.getUsed(resort, lift));
        assertTrue(maintenance.isDue(resort, resort.lifts().get(0)));
        assertFalse(season.getOperation().isOverhauled(resort, lift));
        assertEquals(getCost(lift), season.getBudget().getCurrent().get(Entry.REPAIRS));
    }

    /**
     * Test that a day can end on the very step where the player adds a lift.
     */
    @Test
    void testPlanChanged()
    {
        final GroundPoint town = resort.stations().get(0).getPoint();
        map.getEditor().add(IntStream.range(0, 36)
                                     .mapToObj(i -> Math.toRadians(i * 10.0))
                                     .map(angle -> new GroundPoint(town.x() + 700 * Math.cos(angle),
                                                                   town.y() + 700 * Math.sin(angle)))
                                     .map(top -> map.getEditor().draftLift(List.of(town, top), null))
                                     .filter(draft -> draft.problem() == Problem.NONE)
                                     .findFirst()
                                     .orElseThrow());
        assertTrue(map.getEditor().getResort().lifts().size() > resort.lifts().size());
        final int day = season.getDate().number();
        season.setSpeed(2);
        season.update(1, true);
        assertTrue(season.getDate().number() > day);
        assertEquals(Status.PLANNED, season.getOperation().getLift(resort.lifts().size()));
    }
}
