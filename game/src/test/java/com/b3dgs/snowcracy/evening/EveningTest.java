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
package com.b3dgs.snowcracy.evening;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.snowcracy.calendar.DayHours;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.difficulty.Weight;
import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.TestPath;
import com.b3dgs.snowcracy.visitors.Leg;

/**
 * Test {@link Evening}, {@link Descent} and {@link EveningRules}.
 */
final class EveningTest
{
    /** What the evenings follow. */
    private static final EveningRules RULES = new EveningRules(4, 20, 21, 21.75, 30, 50, 8000, 0.25);
    /** Where the town is. */
    private static final GroundPoint TOWN = new GroundPoint(0, 0);

    /** The evening. */
    private final Evening evening = new Evening(RULES);

    /**
     * Create the test.
     */
    EveningTest()
    {
        super();
    }

    /**
     * Create a straight run down a mountain whose top is at the right.
     * 
     * @param from The node where it starts.
     * @param to The node where it ends.
     * @param top The distance of its top from the town, in meters.
     * @param bottom The distance of its bottom from the town, in meters.
     * @param grade Its grade.
     * @return The run.
     */
    private static Leg run(int from, int to, double top, double bottom, Grade grade)
    {
        return new Leg(Leg.Kind.RUN, from, from, to, TestPath.create(top, bottom), 0, 2, top - bottom, grade, grade);
    }

    /**
     * Plan an evening.
     * 
     * @param gusts The gusts at the top, in kilometers per hour.
     * @param legs What is open.
     */
    private void plan(double gusts, Leg... legs)
    {
        evening.plan(true, List.of(legs), TOWN, top -> gusts);
    }

    /**
     * Get a moment of a day.
     * 
     * @param hour The hour.
     * @return The time, in days.
     */
    private static double at(double hour)
    {
        return 320 + DayHours.getPassed(hour);
    }

    /**
     * Read rules.
     * 
     * @param fireworks The hour of the fireworks.
     * @return The rules.
     */
    private static EveningRules read(String fireworks)
    {
        return EveningRules.read(new JsonReader().read("""
                {"format": "game.evening", "version": 1, "weekday": 4, "descent": 20, "fireworks": %s, "end": 21.75,
                 "seconds": 30, "gusts": 50, "price": 8000, "pleasure": 0.25}""".formatted(fireworks), "test"));
    }

    /**
     * Test that the torches take the longest way to the town, from the top of a run, without a black one.
     */
    @Test
    void testWay()
    {
        plan(0,
             run(1, 0, 1000, 0, Grade.BLUE),
             run(2, 1, 1800, 1000, Grade.RED),
             run(3, 1, 2500, 1000, Grade.BLACK),
             run(2, 4, 1800, 600, Grade.GREEN));
        final List<GroundPoint> points = evening.getDescent().points();
        assertEquals(1800, evening.getDescent().getTop().x(), 1);
        assertTrue(points.get(points.size() - 1).isSame(TOWN));
        for (int i = 1; i < points.size(); i++)
        {
            assertTrue(points.get(i).x() <= points.get(i - 1).x() + 1e-3, "It goes down");
        }
    }

    /**
     * Test that a black run is taken when it is the only way, that a long way stops growing, and that a loop ends.
     */
    @Test
    void testOnlyWay()
    {
        plan(0, run(1, 0, 900, 0, Grade.BLACK), run(1, 2, 900, 100, Grade.GREEN));
        assertEquals(900, evening.getDescent().getTop().x(), 1);
        plan(0,
             run(1, 0, 3200, 0, Grade.BLUE),
             run(2, 1, 4000, 3200, Grade.BLUE),
             run(1, 1, 3300, 3200, Grade.BLUE));
        assertEquals(3200, evening.getDescent().getTop().x(), 1);
    }

    /**
     * Test that without a way to the town the torches come as near to it as they can.
     */
    @Test
    void testNearest()
    {
        plan(0, run(3, 2, 3000, 1500, Grade.BLUE), run(5, 4, 900, 500, Grade.BLUE), run(6, 5, 1200, 900, Grade.RED));
        final List<GroundPoint> points = evening.getDescent().points();
        assertEquals(1200, points.get(0).x(), 1);
        assertEquals(500, points.get(points.size() - 1).x(), 1);
    }

    /**
     * Test that an evening is planned, cancelled by the wind, or not held, and what it costs and brings then.
     */
    @Test
    void testOutlook()
    {
        final Leg run = run(1, 0, 1000, 0, Grade.BLUE);
        assertEquals(Outlook.NONE, evening.getOutlook());
        plan(40, run);
        assertEquals(Outlook.PLANNED, evening.getOutlook());
        assertEquals(8000, evening.getCost());
        assertEquals(0.25, evening.getPleasure());
        assertTrue(evening.isAhead(at(19)));
        assertFalse(evening.isAhead(at(20.5)));
        assertFalse(evening.isAhead(at(26)));
        plan(51, run);
        assertEquals(Outlook.WIND, evening.getOutlook());
        assertEquals(0, evening.getCost());
        assertEquals(0, evening.getPleasure());
        assertNull(evening.getDescent());
        assertNull(evening.getAct(at(20.5)));
        assertFalse(evening.isAhead(at(19)));
        plan(0);
        assertEquals(Outlook.NONE, evening.getOutlook());
        evening.plan(false, List.of(run), TOWN, top -> 0);
        assertEquals(Outlook.NONE, evening.getOutlook());
    }

    /**
     * Test that the torches come first, then the fireworks.
     */
    @Test
    void testActs()
    {
        plan(0, run(1, 0, 1000, 0, Grade.BLUE));
        assertNull(evening.getAct(at(19.9)));
        assertEquals(Act.DESCENT, evening.getAct(at(20.1)));
        assertEquals(0.5, evening.getShare(Act.DESCENT, at(20.5)), 1e-4);
        assertEquals(Act.FIREWORKS, evening.getAct(at(21.1)));
        assertTrue(evening.getShare(Act.DESCENT, at(21.1)) > 1);
        assertEquals(1.0 / 3, evening.getShare(Act.FIREWORKS, at(21.25)), 1e-4);
        assertNull(evening.getAct(at(21.8)));
    }

    /**
     * Test that the price is weighed, and that fireworks before the torches are refused.
     */
    @Test
    void testRules()
    {
        assertEquals(RULES, read("21"));
        assertEquals(16_000, RULES.weigh(new Difficulty(Map.of(Weight.RUNNING, 200))).price());
        assertThrows(DefinitionException.class, () -> read("20"));
        assertThrows(DefinitionException.class, () -> read("22"));
        assertEquals(RULES, RULES.weigh(Difficulty.USUAL));
    }

    /**
     * Test that nobody takes a ski route in the dark, even when it is the only way.
     */
    @Test
    void testRoute()
    {
        plan(0, run(1, 0, 900, 0, Grade.BLUE), run(2, 1, 2000, 900, Grade.ROUTE));
        assertEquals(900, evening.getDescent().getTop().x(), 1);
        plan(0, run(1, 0, 900, 0, Grade.ROUTE));
        assertNull(evening.getDescent());
    }
}
