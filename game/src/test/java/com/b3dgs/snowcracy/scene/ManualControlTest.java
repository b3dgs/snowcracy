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
package com.b3dgs.snowcracy.scene;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.calendar.Pace;
import com.b3dgs.snowcracy.hud.Command;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.operation.Automation;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.resort.TestBlast;
import com.b3dgs.snowcracy.season.Season;

/**
 * Test {@link ManualControl}.
 */
final class ManualControlTest
{
    /**
     * Create the test.
     */
    ManualControlTest()
    {
        super();
    }

    /**
     * Test that the player drops the charges of the line that is selected, once its rule is unticked.
     */
    @Test
    void testBlast()
    {
        final PisteMap map = TestArea.create(Start.DEVELOPED);
        final MapView view = TestArea.open(map, 1280, 720);
        TestBlast.add(map.getEditor(), TestArea.TERRAIN);
        final Season season = TestArea.createSeason(map, true);
        final Planning planning = new Planning(map.getEditor(), view);
        assertTrue(ManualControl.execute(Command.BLASTING, planning, season));
        assertFalse(season.getOperation().getOrders().isAutomatic(Automation.BLASTING));
        while (!season.getBlasts().isReady(0))
        {
            season.setSpeed(Pace.FLYING);
            season.update(0.1, false);
        }
        ManualControl.execute(Command.BLAST_FIRE, planning, season);
        assertFalse(season.getBlasts().isFired(0), "Nothing is selected");
        TestBlast.select(planning, view);
        assertTrue(ManualControl.execute(Command.BLAST_FIRE, planning, season));
        assertTrue(season.getBlasts().isFired(0));
    }
}
