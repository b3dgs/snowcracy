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
package com.b3dgs.snowcracy.staff;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.ToDoubleFunction;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.season.SeasonRules;

/**
 * Test {@link Roster}, {@link Worker} and {@link LifeRules}.
 */
final class RosterTest
{
    /** The people of a trade. */
    private static final int PEOPLE = 100;
    /** Those who live there. */
    private static final int LOCALS = 12;
    /** The days of a winter. */
    private static final int WINTER = 130;

    /** The rules of the game. */
    private final LifeRules rules = SeasonRules.load(Game.createResources()).staff().life();
    /** The people. */
    private final Roster roster = new Roster(rules, 5);

    /**
     * Create the test.
     */
    RosterTest()
    {
        super();
        roster.hire(Trade.CREW, PEOPLE, LOCALS);
    }

    /**
     * Live a whole winter.
     * 
     * @param load The work for each one.
     * @param pay The pay, in percent.
     */
    private void live(double load, int pay)
    {
        for (int i = 0; i < WINTER; i++)
        {
            roster.pass(trade -> load, pay, i);
        }
    }

    /**
     * Get the average of something.
     * 
     * @param value What it is.
     * @return The average.
     */
    private double average(ToDoubleFunction<Worker> value)
    {
        return roster.getPeople().stream().mapToDouble(value).average().orElseThrow();
    }

    /**
     * Test that work takes the form, much more so with too few people, and that rest gives it back.
     */
    @Test
    void testForm()
    {
        assertEquals(1, average(Worker::getForm));
        live(1, StaffRules.USUAL);
        final double usual = average(Worker::getForm);
        assertEquals(Worker.USUAL_FORM, usual, 0.03);
        live(1 + rules.cover(), StaffRules.USUAL);
        assertTrue(average(Worker::getForm) < usual - 0.1);
        live(0, StaffRules.USUAL);
        assertEquals(1, average(Worker::getForm), 0.01);
    }

    /**
     * Test that the pay and the form make the mood.
     */
    @Test
    void testMood()
    {
        live(1, StaffRules.USUAL);
        final double usual = average(Worker::getMood);
        assertEquals(Worker.USUAL_MOOD, usual, 0.05);
        live(1, 120);
        assertTrue(average(Worker::getMood) > usual + 0.1);
        live(1, 80);
        assertTrue(average(Worker::getMood) < usual - 0.1);
        live(1, StaffRules.USUAL);
        live(1 + rules.cover(), StaffRules.USUAL);
        assertTrue(average(Worker::getMood) < usual - 0.05, "Tired people are less happy");
    }

    /**
     * Test that a day of work teaches the trade, and that skill and form make the work.
     */
    @Test
    void testSkill()
    {
        final double before = average(Worker::getSkill);
        live(0, StaffRules.USUAL);
        assertEquals(before, average(Worker::getSkill));
        live(1, StaffRules.USUAL);
        assertTrue(average(Worker::getSkill) > before + 0.05);
        assertTrue(average(Worker::getSkill) < 1);

        final List<Worker> there = roster.getPeople().stream().filter(worker -> !worker.isAway()).toList();
        final Worker worst = there.stream().min((a, b) -> Double.compare(a.getSkill(), b.getSkill())).orElseThrow();
        final Worker best = there.stream().max((a, b) -> Double.compare(a.getSkill(), b.getSkill())).orElseThrow();
        assertTrue(best.getWork() > worst.getWork());
    }

    /**
     * Test that a few people are off each day, for every reason, never too many together, and that they come back.
     */
    @Test
    void testDaysOff()
    {
        final Set<Absence> met = EnumSet.noneOf(Absence.class);
        roster.hire(Trade.DRIVERS, 2, 2);
        int off = 0;
        for (int i = 0; i < 10 * WINTER; i++)
        {
            roster.pass(trade -> 1, StaffRules.USUAL, i);
            off += roster.countAway(Trade.CREW);
            assertTrue(roster.countAway(Trade.CREW) <= Math.ceil(rules.away() * PEOPLE));
            assertTrue(roster.countAway(Trade.DRIVERS) <= 1, "A small team never stops as a whole");
            for (final Worker worker : roster.getPeople())
            {
                if (worker.isAway())
                {
                    met.add(worker.getAbsence());
                    assertEquals(0, worker.getWork());
                }
                else
                {
                    assertNull(worker.getAbsence());
                }
            }
        }
        assertEquals(EnumSet.allOf(Absence.class), met);
        assertEquals(0.05, off / (double) (10 * WINTER * PEOPLE), 0.02);
    }

    /**
     * Test that those who live there come back every winter, and others more when the pay was good.
     */
    @Test
    void testReturn()
    {
        final Roster poor = new Roster(rules, 5);
        poor.hire(Trade.CREW, PEOPLE, LOCALS);
        for (int i = 0; i < WINTER; i++)
        {
            poor.pass(trade -> 1, 80, i);
        }
        poor.leave(WINTER);
        live(1, 120);
        final double skill = roster.getPeople().get(0).getSkill();
        roster.leave(WINTER);
        assertTrue(roster.count(Trade.CREW) > poor.count(Trade.CREW));
        assertTrue(poor.count(Trade.CREW) > LOCALS);
        assertTrue(roster.count(Trade.CREW) < PEOPLE);
        final Worker first = roster.getPeople().get(0);
        assertEquals(skill, first.getSkill());
        assertEquals(1, first.getWinters());
        assertEquals(1, first.getForm());
        assertFalse(first.isAway());

        final int back = roster.count(Trade.CREW);
        assertEquals(back * (1 + rules.seniority()) + 10, roster.getPays(Trade.CREW, back + 10), 1e-6);
        roster.hire(Trade.CREW, PEOPLE, LOCALS);
        assertEquals(PEOPLE, roster.count(Trade.CREW));
        assertEquals(0, roster.getPeople().get(PEOPLE - 1).getWinters());
        roster.hire(Trade.CREW, back - 1, LOCALS);
        assertEquals(back - 1, roster.count(Trade.CREW));
        assertTrue(roster.getPeople().stream().allMatch(worker -> worker.getWinters() == 1));
    }

    /**
     * Test that a saved game goes on as if it had not stopped.
     */
    @Test
    void testSaved()
    {
        live(1.1, StaffRules.USUAL);
        final StateWriter file = new StateWriter();
        roster.write(file);
        final Roster read = new Roster(rules, 5);
        read.read(new StateReader(new JsonReader().read(file.end(), "test").asObject()));
        read.pass(trade -> 1, StaffRules.USUAL, WINTER);
        roster.pass(trade -> 1, StaffRules.USUAL, WINTER);
        read.hire(Trade.CREW, PEOPLE + 1, LOCALS);
        roster.hire(Trade.CREW, PEOPLE + 1, LOCALS);
        final StateWriter first = new StateWriter();
        final StateWriter second = new StateWriter();
        roster.write(first);
        read.write(second);
        assertEquals(new String(first.end(), StandardCharsets.UTF_8),
                     new String(second.end(), StandardCharsets.UTF_8));
        assertEquals(roster.getPeople().stream().map(Worker::getName).toList(),
                     read.getPeople().stream().map(Worker::getName).toList());
    }
}
