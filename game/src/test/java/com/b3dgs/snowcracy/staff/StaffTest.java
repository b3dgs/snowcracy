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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.calendar.Period;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.difficulty.Weight;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.season.SeasonRules;

/**
 * Test {@link Staff}, {@link Labor} and {@link StaffRules}.
 */
final class StaffTest
{
    /** Winters enough to meet every kind. */
    private static final int WINTERS = 1000;

    /** The rules of the game. */
    private final StaffRules rules = SeasonRules.load(Game.createResources()).staff();
    /** The winter season. */
    private final Period winter = SeasonRules.load(Game.createResources()).calendar().winter();
    /** The resort. */
    private final Resort resort = TestArea.create(Start.DEVELOPED).getEditor().getResort();
    /** The part of the people wanted who come. */
    private double workers = 1;
    /** Whether the game chooses the pay. */
    private boolean automatic = true;
    /** The staff. */
    private final Staff staff = new Staff(rules, 5, () -> workers, () -> automatic);

    /**
     * Create the test.
     */
    StaffTest()
    {
        super();
        staff.count(resort, lift -> true, run -> true);
    }

    /**
     * Get the people who look for work in a winter.
     * 
     * @param used The rules.
     * @param index The number of the winter.
     * @return The part of the people wanted who come.
     */
    private double find(StaffRules used, int index)
    {
        return new Labor(used, 5, winter).getWorkers(new GameDate(index * GameDate.YEAR + winter.first()));
    }

    /**
     * Read what was written.
     * 
     * @param file What was written.
     * @return The reader.
     */
    private static StateReader open(StateWriter file)
    {
        return new StateReader(new JsonReader().read(file.end(), "test").asObject());
    }

    /**
     * Test that a usual winter has everybody at the usual pay, and that a small resort never lacks anybody.
     */
    @Test
    void testUsual()
    {
        assertFalse(staff.isScarce());
        assertTrue(staff.getNeeded(Trade.CREW) > rules.crew().locals());
        assertEquals(staff.getNeeded(Trade.CREW), staff.getHired(Trade.CREW));
        assertEquals(0, staff.getMissing(Trade.DRIVERS));
        assertEquals(StaffRules.USUAL, staff.getPay());
        assertEquals(1, staff.getMood());
        final double wages = staff.getNeeded(Trade.CREW) * rules.crew().wage()
                             + staff.getNeeded(Trade.DRIVERS) * rules.drivers().wage();
        assertEquals(Math.round(wages), staff.getWages());

        workers = rules.worst();
        staff.count(resort, resort.lifts().get(0)::equals, run -> false);
        assertTrue(staff.isScarce());
        assertEquals(0, staff.getMissing(Trade.CREW));
        assertEquals(0, staff.getNeeded(Trade.DRIVERS));
    }

    /**
     * Test that the game pays more when few people look for work, up to its limit, and that some are then missing.
     */
    @Test
    void testScarce()
    {
        workers = 0.9;
        assertTrue(staff.getPay() > StaffRules.USUAL);
        assertEquals(0, staff.getMissing(Trade.CREW));

        workers = rules.worst();
        assertEquals(rules.automatic(), staff.getPay());
        assertTrue(staff.getMissing(Trade.CREW) > 0);
        assertTrue(staff.getMood() < 1);
        assertEquals(staff.getHired(Trade.CREW), staff.getTeam().crew());
    }

    /**
     * Test that the player starts from the pay of the game, and can only raise it in winter, for the next day.
     */
    @Test
    void testPay()
    {
        workers = rules.worst();
        automatic = false;
        staff.startPay();
        assertEquals(rules.automatic(), staff.getPay());
        staff.changePay(-1);
        assertEquals(rules.automatic() - rules.step(), staff.getPay());
        staff.changePay(-WINTERS);
        assertEquals(rules.lowest(), staff.getPay());
        assertFalse(staff.canLower());

        staff.start();
        final int hired = staff.getHired(Trade.CREW);
        assertFalse(staff.canLower());
        staff.changePay(2);
        assertTrue(staff.canLower(), "It is not signed yet");
        assertEquals(rules.lowest(), staff.getPay());
        assertTrue(staff.getExpected(Trade.CREW) > hired);
        assertTrue(staff.getNextWages() > staff.getWages());
        staff.pass(0, 0, 1);
        assertEquals(rules.lowest() + 2 * rules.step(), staff.getPay());
        assertTrue(staff.getHired(Trade.CREW) > hired);
        staff.changePay(-WINTERS);
        assertEquals(rules.lowest() + 2 * rules.step(), staff.getNext());
        staff.changePay(WINTERS);
        assertFalse(staff.canRaise());
        staff.pass(0, 0, 1);
        assertEquals(0, staff.getMissing(Trade.CREW), "The highest pay brings nearly everybody");

        automatic = true;
        staff.pass(0, 0, 1);
        assertEquals(rules.highest(), staff.getPay(), "Nobody accepts less in winter");
        staff.end(2);
        assertEquals(rules.automatic(), staff.getPay());
    }

    /**
     * Test that the people of the winter do the work, a little more than theirs, and that some come back for less work
     * to find.
     */
    @Test
    void testTeam()
    {
        assertTrue(staff.getPeople().isEmpty());
        staff.start();
        assertTrue(staff.isSigned());
        final int needed = staff.getNeeded(Trade.CREW);
        assertEquals(needed + staff.getNeeded(Trade.DRIVERS), staff.getPeople().size());
        assertTrue(staff.getTeam().crew() >= needed);
        assertEquals(1, staff.getMood(), 0.02);
        final int newcomers = Math.round(needed * (float) rules.worst());
        for (int i = 0; i < 100; i++)
        {
            staff.pass(needed, 0, i);
        }
        assertEquals(needed + staff.getNeeded(Trade.DRIVERS), staff.getPeople().size());
        staff.end(100);
        assertFalse(staff.isSigned());
        workers = rules.worst();
        automatic = false;
        assertTrue(staff.getPeople().size() > rules.crew().locals());
        assertTrue(staff.getHired(Trade.CREW) > newcomers, "Those who come back make the next winter easier");
        final Worker known = staff.getPeople().get(0);
        assertEquals(Math.round(rules.crew().wage() * (1 + rules.life().seniority())), staff.getSalary(known));
    }

    /**
     * Test that the pay is found again in a saved game, and that a game saved before has the pay of the game.
     */
    @Test
    void testSaved()
    {
        automatic = false;
        staff.changePay(3);
        staff.start();
        staff.changePay(1);
        final StateWriter file = new StateWriter();
        staff.write(file);

        final Staff read = new Staff(rules, 5, () -> workers, () -> automatic);
        read.read(open(file));
        assertEquals(staff.getPay(), read.getPay());
        assertEquals(staff.getNext(), read.getNext());

        read.read(open(new StateWriter()));
        assertEquals(StaffRules.USUAL, read.getPay());
    }

    /**
     * Test that the first winter has enough people, that some of the others do not, and that the days of a winter and
     * those before it have the same ones.
     */
    @Test
    void testLabor()
    {
        assertTrue(find(rules, 0) >= 1);
        int few = 0;
        for (int i = 1; i <= WINTERS; i++)
        {
            final double found = find(rules, i);
            assertTrue(found >= rules.worst() && found <= rules.plenty());
            few += found < 1 ? 1 : 0;
        }
        assertEquals(rules.chance(), few / (double) WINTERS, 0.05);

        final Labor labor = new Labor(rules, 5, winter);
        final double found = find(rules, 3);
        assertEquals(found, labor.getWorkers(new GameDate(3 * GameDate.YEAR + winter.last() + 1)));
        assertEquals(found, labor.getWorkers(new GameDate(4 * GameDate.YEAR + winter.last())));
    }

    /**
     * Test that the difficulty changes how often few people come, and that the running costs change the wages.
     */
    @Test
    void testDifficulty()
    {
        final StaffRules easy = rules.weigh(new Difficulty(Map.of(Weight.HIRING, 0, Weight.RUNNING, 200)));
        assertEquals(2 * rules.crew().wage(), easy.crew().wage());
        final StaffRules hard = rules.weigh(new Difficulty(Map.of(Weight.HIRING, 300)));
        for (int i = 1; i < WINTERS; i++)
        {
            assertTrue(find(easy, i) >= 1);
            assertTrue(find(hard, i) < 1);
        }
    }
}
