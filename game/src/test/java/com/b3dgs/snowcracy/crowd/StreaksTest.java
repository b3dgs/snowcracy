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
package com.b3dgs.snowcracy.crowd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.resort.Path;

/**
 * Test {@link Streaks}.
 */
final class StreaksTest
{
    /** A step of the game, in seconds. */
    private static final double STEP = 1.0 / 60;

    /** The trails. */
    private final Streaks streaks = new Streaks();

    /**
     * Create the test.
     */
    StreaksTest()
    {
        super();
    }

    /**
     * Open two runs.
     */
    @BeforeEach
    void open()
    {
        final PisteMap map = TestArea.create(Start.EMPTY);
        final Path path = map.getEditor().getResort().town().roads().get(0);
        final Track track = new Track(TestArea.open(map, 1280, 800), path);
        streaks.open(new Track[]
        {
            track, track
        });
    }

    /**
     * Test that a trail is whole where a skier passed, on its lane only, and fades evenly without any blink.
     */
    @Test
    void testPass()
    {
        streaks.pass(1, 0, 0.2, 0.6);
        assertEquals(0, streaks.getTrail(1, 0, 0.1));
        assertTrue(streaks.getTrail(1, 0, 0.4) > 0.8);
        assertEquals(0, streaks.getTrail(1, 0, 0.7));
        assertEquals(0, streaks.getTrail(1, 1, 0.4));
        assertEquals(0, streaks.getTrail(0, 0, 0.4));

        double before = streaks.getTrail(1, 0, 0.4);
        for (int i = 0; i < 60; i++)
        {
            streaks.update(STEP, true);
            final double trail = streaks.getTrail(1, 0, 0.4);
            assertTrue(trail < before || trail == 0);
            assertTrue(before - trail < 0.25, "It goes away smoothly");
            before = trail;
        }
        assertEquals(0, before);
    }

    /**
     * Test that the trail of a skier has no hole between two steps, up to the end of the run, and is older behind.
     */
    @Test
    void testFlow()
    {
        for (int i = 0; i < 10; i++)
        {
            streaks.update(STEP, true);
            streaks.pass(0, 1, i / 10.0, (i + 1) / 10.0);
        }
        double before = 0;
        for (int i = 1; i <= 100; i++)
        {
            final double trail = streaks.getTrail(0, 1, i / 100.0);
            assertTrue(trail > 0 && trail >= before - 1e-9, "At " + i + " %");
            before = trail;
        }
    }

    /**
     * Test that the trails of two skiers have their own colors.
     */
    @Test
    void testColor()
    {
        streaks.pass(0, 0, 0, 1);
        final int first = streaks.getColor(0, 0, 0.5);
        streaks.pass(0, Streaks.LANES, 0, 1);
        assertNotEquals(first, streaks.getColor(0, 0, 0.5));
    }
}
