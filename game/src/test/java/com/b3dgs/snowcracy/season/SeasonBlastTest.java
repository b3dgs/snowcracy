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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.BooleanSupplier;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.snowcracy.avalanche.DangerLevel;
import com.b3dgs.snowcracy.economy.Entry;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.operation.Automation;
import com.b3dgs.snowcracy.operation.Status;
import com.b3dgs.snowcracy.resort.BlastLine;
import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.resort.TestBlast;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * Test the blasting lines of a {@link Season}.
 */
final class SeasonBlastTest
{
    /** More steps than a year needs. */
    private static final int LIMIT = 20_000;

    /** The area. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** Its days. */
    private final Season season;
    /** The run that the line keeps safe, made a ski route. */
    private final int route;

    /**
     * Create the test: a resort with a ski route and a line over it, both built.
     */
    SeasonBlastTest()
    {
        super();
        final BlastDays days = TestArea.createSeason(map, true).getBlasts();
        final List<GroundPoint> ends = TestBlast.findEnds(map.getEditor(),
                                                          TestArea.TERRAIN,
                                                          line -> days.getSafe(getResort(), List.of(line)).size());
        final BlastLine line = map.getEditor().draftBlast(ends).line();
        route = getResort().runs().indexOf(days.getSafe(getResort(), List.of(line)).get(0));
        map.getEditor().setGrade(route, Grade.ROUTE);
        map.getEditor().add(map.getEditor().draftBlast(ends));
        season = TestArea.createSeason(map, true);
    }

    /**
     * Get the resort.
     * 
     * @return The resort.
     */
    private Resort getResort()
    {
        return map.getEditor().getResort();
    }

    /**
     * Let the days pass, whatever stops the time.
     * 
     * @param wanted Tells when to stop.
     */
    private void pass(BooleanSupplier wanted)
    {
        int steps = 0;
        while (!wanted.getAsBoolean())
        {
            if (season.isPaused())
            {
                season.togglePause();
                season.setSpeed(2);
            }
            TestArea.pass(season);
            steps++;
            assertTrue(steps < LIMIT, "It never comes");
        }
    }

    /**
     * Tell whether avalanches threaten on a day when the line can work.
     * 
     * @return <code>true</code> if it is so.
     */
    private boolean isThreatened()
    {
        return season.isWinter() && season.getOperation().getDanger().isAtLeast(DangerLevel.HIGH)
               && season.getBlasts().getStatus(0) == Status.OPEN;
    }

    /**
     * Test that the line works by itself when avalanches threaten, which keeps the route from closing, and that each
     * morning is paid.
     */
    @Test
    void testAutomatic()
    {
        final BlastDays blasts = season.getBlasts();
        assertFalse(blasts.isReady(0));
        pass(this::isThreatened);
        assertTrue(blasts.isFired(0));
        assertFalse(blasts.isReady(0), "Once a day");
        assertEquals(1, blasts.getFired().size());
        final Run run = getResort().runs().get(route);
        assertTrue(blasts.isHelped(run));
        assertNotEquals(Status.AVALANCHE, season.getOperation().getRun(route));

        final int charges = getResort().blasts().get(0).drops().size();
        final long before = season.getBudget().getCurrent().get(Entry.BLASTS);
        final int today = season.getDate().number();
        pass(() -> season.getDate().number() > today);
        final long paid = season.getBudget().getCurrent().get(Entry.BLASTS) - before;
        assertEquals(0, paid % blasts.getRules().getCost(charges));
        assertTrue(paid > 0);
        assertFalse(blasts.isRemovable(0), "It is built, and it is the winter");
    }

    /**
     * Test that the line waits for the player once the rule is unticked, and that the route opens as soon as it is used.
     */
    @Test
    void testManual()
    {
        season.toggle(Automation.BLASTING);
        final BlastDays blasts = season.getBlasts();
        pass(() -> isThreatened() && season.getOperation().getRun(route) == Status.AVALANCHE);
        assertFalse(blasts.isFired(0));
        assertTrue(blasts.isReady(0));
        blasts.fire(0);
        season.refresh();
        assertTrue(blasts.isFired(0));
        assertNotEquals(Status.AVALANCHE, season.getOperation().getRun(route));

        final StateWriter file = new StateWriter();
        season.write(file);
        final Season next = TestArea.createSeason(map, true);
        next.read(new StateReader(new JsonReader().read(file.end(), "test").asObject()));
        next.refresh();
        assertTrue(next.getBlasts().isFired(0), "The saved game knows it");
    }

    /**
     * Test that a line is built in the works season, for days, then paid, and that it can be removed until the winter.
     */
    @Test
    void testWorks()
    {
        final PisteMap other = TestArea.create(Start.DEVELOPED);
        final Season days = TestArea.createSeason(other, true);
        final BlastLine line = TestBlast.add(other.getEditor(), TestArea.TERRAIN);
        days.refresh();
        assertEquals(Status.PLANNED, days.getBlasts().getStatus(0));
        assertTrue(days.getBlasts().isRemovable(0));
        final long cost = days.getBudget().getPrices().getBlastCost(line.length());
        assertEquals(cost, days.getBudget().getPlanned(other.getEditor().getResort()));
        final double first = days.getTime();
        int steps = 0;
        while (days.getBlasts().getStatus(0) == Status.PLANNED)
        {
            if (days.isPaused())
            {
                days.togglePause();
                days.setSpeed(2);
            }
            TestArea.pass(days);
            steps++;
            assertTrue(steps < LIMIT, "Never built");
        }
        assertTrue(days.getTime() - first >= 2, "It takes days");
        assertEquals(0, days.getBudget().getPlanned(other.getEditor().getResort()));
    }
}
