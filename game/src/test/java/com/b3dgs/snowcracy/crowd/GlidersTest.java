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
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.resort.TestTrail;
import com.b3dgs.snowcracy.season.Season;

/**
 * Test {@link Gliders}.
 */
final class GlidersTest
{
    /** The duration of a step, in seconds. */
    private static final double STEP = 0.1;

    /**
     * Create the test.
     */
    GlidersTest()
    {
        super();
    }

    /**
     * Test that the skiers are seen on the open trails, glide, and go away at night or when the time is too fast.
     */
    @Test
    void testGlide()
    {
        final PisteMap map = TestArea.create(Start.EMPTY);
        final MapView view = TestArea.open(map, 1280, 800);
        final Season season = TestArea.createSeason(map, false);
        TestTrail.add(map.getEditor());
        season.refresh();
        final Gliders gliders = new Gliders();
        gliders.show(view, map.getEditor().getResort(), season.getNordic());
        assertEquals(0, gliders.count(), "The trail is not built");

        while (season.getNordic().countSkiers() == 0)
        {
            if (season.isPaused())
            {
                season.togglePause();
                season.setSpeed(2);
            }
            season.update(STEP, true);
        }
        gliders.show(view, map.getEditor().getResort(), season.getNordic());
        assertTrue(gliders.count() > 0 && gliders.count() <= Gliders.MOST);
        final Spot before = new Spot();
        gliders.locate(0, before);
        gliders.update(1, 1, false);
        assertEquals(1, gliders.getAlpha());
        final Spot after = new Spot();
        gliders.locate(0, after);
        assertTrue(before.x != after.x || before.y != after.y);

        gliders.update(1, 1, true);
        gliders.locate(0, before);
        assertEquals(after.x, before.x, "The time is stopped");
        gliders.update(1, 0, false);
        assertEquals(0, gliders.getAlpha(), "Too fast to see them");
        gliders.update(1, 1, false);
        gliders.setNight(true);
        gliders.update(1, 1, false);
        assertEquals(0, gliders.getAlpha(), "Closed for the night");
    }
}
