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
package com.b3dgs.snowcracy.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.economy.Entry;
import com.b3dgs.snowcracy.economy.Ledger;
import com.b3dgs.snowcracy.season.Notice;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.terrain.Area;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Test the winters of the mountains made by hand.
 */
final class AreaWintersTest
{
    /** The winters played. */
    private static final int WINTERS = 3;
    /** More parts of a day than these winters have. */
    private static final int LIMIT = 1_000_000;

    /**
     * Create the test.
     */
    AreaWintersTest()
    {
        super();
    }

    /**
     * Test that the gentle mountain for families keeps enough snow: left to itself and without snow cannons, its whole
     * resort is open for half of the days and earns money.
     */
    @Test
    void testHills()
    {
        final PisteMap map = new PisteMap(new Terrain(Area.HILLS.createSettings(3)), Start.DEVELOPED);
        final Season season = TestArea.createSeason(map, true);
        int winters = 0;
        int open = 0;
        int days = 0;
        long earned = 0;
        season.setSpeed(2);
        for (int i = 0; i < LIMIT && winters < WINTERS; i++)
        {
            if (season.isPaused())
            {
                if (season.getNotice() == Notice.WINTER_ENDS)
                {
                    winters++;
                    open += season.getReport().getOpenDays();
                    days += season.getReport().getDays();
                    final Ledger accounts = season.getReport().getAccounts();
                    earned += accounts.getResult() + accounts.get(Entry.WORKS);
                }
                season.setSpeed(2);
            }
            TestArea.pass(season);
        }
        assertEquals(WINTERS, winters);
        assertTrue(2 * open > days, open + " days open of " + days);
        assertTrue(earned > 0, "Earned " + earned);
    }
}
