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
package com.b3dgs.snowcracy.resort;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import org.junit.jupiter.api.Test;

/**
 * Test {@link Growth}.
 */
final class GrowthTest
{
    /**
     * Create the test.
     */
    GrowthTest()
    {
        super();
    }

    /**
     * Test that a part of a resort has its share of lifts, some runs, and that skiers go everywhere and come back.
     */
    @Test
    void testCut()
    {
        final Resort whole = TestArea.create(Start.DEVELOPED).getEditor().getResort();
        int before = 0;
        for (int percent = 5; percent < 100; percent += 5)
        {
            final Resort part = new Growth(whole).cut(percent / 100.0);
            assertEquals(Math.max(1, Math.round(whole.lifts().size() * percent / 100.0)), part.lifts().size());
            assertEquals(0, new Access(part).countUnlinked());
            assertTrue(part.runs().size() >= before);
            assertTrue(part.runs().size() > 0);
            assertSame(whole.town(), part.town());
            before = part.runs().size();
        }
        assertTrue(before <= whole.runs().size());
        assertSame(whole, new Growth(whole).cut(1));
        final Resort half = TestArea.create(new Start(50)).getEditor().getResort();
        assertEquals(new Growth(whole).cut(0.5).lifts(), half.lifts());
    }
}
