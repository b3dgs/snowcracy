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
package com.b3dgs.snowcracy.maintenance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.season.SeasonRules;

/**
 * Test {@link Maintenance} and {@link MaintenanceRules}.
 */
final class MaintenanceTest
{
    /** The days of a winter. */
    private static final int WINTER = 146;

    /** The rules of the game. */
    private final MaintenanceRules rules = SeasonRules.load(Game.createResources()).maintenance();
    /** The resort. */
    private final Resort resort = TestArea.create(Start.DEVELOPED).getEditor().getResort();
    /** The first lift. */
    private final Lift lift = resort.lifts().get(0);
    /** The state of the lifts. */
    private final Maintenance maintenance = new Maintenance(rules, 5, WINTER);

    /**
     * Create the test.
     */
    MaintenanceTest()
    {
        super();
    }

    /**
     * Let days pass.
     * 
     * @param days The number of days.
     * @param use How full the lifts are.
     */
    private void run(int days, double use)
    {
        for (int i = 0; i < days; i++)
        {
            maintenance.pass(resort, index -> true, index -> use);
        }
    }

    /**
     * Count the breakdowns over many days, without letting the lifts wear.
     * 
     * @return The breakdowns.
     */
    private int count()
    {
        int breakdowns = 0;
        for (int day = 0; day < 2000; day++)
        {
            breakdowns += maintenance.breakDown(resort, day, index -> true).size();
        }
        return breakdowns;
    }

    /**
     * Test that a lift wears when it is open, more when it is full, and that its overhaul is due then late.
     */
    @Test
    void testWear()
    {
        final double life = rules.getLife(lift.type());
        assertEquals(life, maintenance.getDaysLeft(resort, lift));
        assertEquals(0, maintenance.getUsed(resort, lift));
        maintenance.pass(resort, index -> false, index -> 1);
        assertEquals(life, maintenance.getDaysLeft(resort, lift));

        run(10, 0);
        final double idle = life - maintenance.getDaysLeft(resort, lift);
        run(10, 1);
        final double busy = life - maintenance.getDaysLeft(resort, lift) - idle;
        assertTrue(idle > 0);
        assertTrue(busy > idle);
        assertFalse(maintenance.isDue(resort, lift));

        while (!maintenance.isDue(resort, lift))
        {
            run(1, 1);
        }
        assertTrue(maintenance.getDaysLeft(resort, lift) > 0);
        run(WINTER, 1);
        assertTrue(maintenance.getUsed(resort, lift) > 1);
    }

    /**
     * Test that the works make a new or an overhauled lift like new, even when what is kept depends on the wear.
     */
    @Test
    void testBuild()
    {
        run(10, 0.5);
        final double used = maintenance.getUsed(resort, lift);
        maintenance.build(resort, kept -> maintenance.getUsed(resort, kept) > 0);
        assertEquals(used, maintenance.getUsed(resort, lift));
        maintenance.build(resort, kept -> !kept.equals(lift));
        assertEquals(0, maintenance.getUsed(resort, lift));
        assertTrue(maintenance.getUsed(resort, resort.lifts().get(1)) > 0);
    }

    /**
     * Test that worn lifts break down more often, that closed ones do not, and that repairs are short or long.
     */
    @Test
    void testBreakdowns()
    {
        assertTrue(maintenance.breakDown(resort, 1, index -> false).isEmpty());
        final int usual = count();
        final double expected = 2000 * resort.lifts().size() * rules.chance();
        assertEquals(expected, usual, expected / 3);
        run(1000, 1);
        assertTrue(count() > 2 * usual);

        boolean brief = false;
        boolean serious = false;
        for (int day = 0; day < 2000; day++)
        {
            for (final Breakdown breakdown : maintenance.breakDown(resort, day, index -> true))
            {
                final int least = breakdown.serious() ? rules.shortest() : 1;
                final int most = breakdown.serious() ? rules.longest() : rules.brief();
                assertTrue(breakdown.days() >= least && breakdown.days() <= most);
                brief |= !breakdown.serious();
                serious |= breakdown.serious();
            }
        }
        assertTrue(brief);
        assertTrue(serious);
    }

    /**
     * Test that a repair takes its days, then ends.
     */
    @Test
    void testRepair()
    {
        int day = 0;
        List<Breakdown> breakdowns = List.of();
        while (breakdowns.isEmpty())
        {
            day++;
            breakdowns = maintenance.breakDown(resort, day, index -> true);
        }
        final Breakdown breakdown = breakdowns.get(0);
        for (int left = breakdown.days(); left > 0; left--)
        {
            assertEquals(left, maintenance.getRepair(resort, breakdown.lift()));
            maintenance.pass(resort, index -> false, index -> 0);
        }
        assertEquals(0, maintenance.getRepair(resort, breakdown.lift()));
    }

    /**
     * Test that the lifts there at the start have a past, that the state is saved, and that older games have new lifts.
     */
    @Test
    void testSave()
    {
        maintenance.age(resort);
        for (final Lift old : resort.lifts())
        {
            assertTrue(maintenance.getUsed(resort, old) <= rules.oldest());
            assertFalse(maintenance.isDue(resort, old));
        }
        count();
        final StateWriter writer = new StateWriter();
        maintenance.write(resort, writer);
        final Maintenance other = new Maintenance(rules, 5, WINTER);
        other.read(resort, new StateReader(new JsonReader().read(writer.end(), "test").asObject()));
        for (final Lift old : resort.lifts())
        {
            assertEquals(maintenance.getUsed(resort, old), other.getUsed(resort, old));
            assertEquals(maintenance.getRepair(resort, old), other.getRepair(resort, old));
        }
        other.read(resort, new StateReader(new JsonReader().read("{}", "test").asObject()));
        assertEquals(0, other.getUsed(resort, lift));
        assertEquals(0, other.getRepair(resort, lift));
    }
}
