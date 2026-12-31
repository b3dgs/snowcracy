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
package com.b3dgs.snowcracy.goals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * Test {@link Goals}, with {@link GoalRules} and {@link GoalRule}.
 */
final class GoalsTest
{
    /** The rules of the game. */
    private final GoalRules rules = GoalRules.read(Game.createResources()
                                                       .readJson(new ResourceKey("season/goals.json"),
                                                                 new JsonReader()));

    /**
     * Create the test.
     */
    GoalsTest()
    {
        super();
    }

    /**
     * Test that the levels grow after the ones of the file, or end.
     */
    @Test
    void testLevels()
    {
        final GoalRule endless = new GoalRule(List.of(10.0, 30.0), 2);
        assertEquals(0, endless.getLevel(9.9));
        assertEquals(1, endless.getLevel(10));
        assertEquals(2, endless.getLevel(59));
        assertEquals(60, endless.getTarget(3), 0);
        assertEquals(4, endless.getLevel(120));
        final GoalRule ended = new GoalRule(List.of(2.0, 3.0), 0);
        assertEquals(2, ended.getLevel(1000));
        assertFalse(ended.hasLevel(3));
        assertEquals(3, ended.getTarget(3), 0);
    }

    /**
     * Test that each goal can be reached, and that some have no end.
     */
    @Test
    void testRules()
    {
        int endless = 0;
        for (final Goal goal : Goal.values())
        {
            assertTrue(rules.get(goal).getTarget(1) > 0, goal.name());
            endless += rules.get(goal).hasLevel(100) ? 1 : 0;
        }
        assertTrue(endless >= 3);
    }

    /**
     * Test that a level is told once, that nothing is lost, and that what is there at the start is not told.
     */
    @Test
    void testFollow()
    {
        final Goals goals = new Goals(rules);
        goals.start(goal -> goal == Goal.RUNS ? 6 : 0);
        assertEquals(1, goals.getLevel(Goal.RUNS));
        assertNull(goals.getNew(0));
        goals.follow(goal -> goal == Goal.COLORS ? 2 : 0, 100);
        assertEquals(Goal.COLORS, goals.getNew(100));
        assertNull(goals.getNew(200));
        assertEquals(2, goals.count());
        assertEquals(6, goals.getBest(Goal.RUNS), 0);
        goals.follow(goal -> 2, 300);
        assertEquals(1, goals.getLevel(Goal.COLORS));
        goals.follow(goal -> goal == Goal.COLORS ? 4 : 0, 400);
        assertEquals(4, goals.getTarget(Goal.COLORS), 0);
    }

    /**
     * Test that a saved game keeps what is achieved and what is new.
     */
    @Test
    void testSave()
    {
        final Goals goals = new Goals(rules);
        goals.start(goal -> goal == Goal.RUNS ? 6 : 0);
        goals.follow(goal -> goal == Goal.DROP ? 800 : 0, 100);
        final StateWriter file = new StateWriter();
        goals.write(file);
        final Goals read = new Goals(rules);
        read.read(new StateReader(new JsonReader().read(file.end(), "test").asObject()));
        assertEquals(goals.count(), read.count());
        assertEquals(800, read.getBest(Goal.DROP), 0);
        assertEquals(Goal.DROP, read.getNew(101));
        assertNull(read.getNew(150));
    }
}
