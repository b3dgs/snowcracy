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
package com.b3dgs.snowcracy.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.maintenance.Maintenance;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.operation.Automation;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.strings.Strings;

/**
 * Test {@link MaintenanceText}.
 */
final class MaintenanceTextTest
{
    /** The area with a resort. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** The resort. */
    private final Resort resort = map.getEditor().getResort();
    /** A lift. */
    private final Lift lift = resort.lifts().get(0);
    /** Its days. */
    private final Season season = TestArea.createSeason(map, true);
    /** The state of its lifts. */
    private final Maintenance maintenance = season.getOperation().getMaintenance();

    /**
     * Create the test.
     */
    MaintenanceTextTest()
    {
        super();
    }

    /**
     * Get what is told of a lift, in each language, each text complete.
     * 
     * @return The texts of the first language.
     */
    private List<String> getLift()
    {
        final List<List<String>> all = new ArrayList<>();
        for (final String language : Strings.LANGUAGES)
        {
            final List<String> lines = new ArrayList<>();
            new MaintenanceText(Strings.load(Game.createResources(), language)).addLift(lines, season, resort, lift);
            assertEquals(2, lines.size());
            lines.forEach(line -> assertFalse(line.contains("{"), line));
            all.add(lines);
        }
        return all.get(0);
    }

    /**
     * Get what is told of the resort.
     * 
     * @return The lines.
     */
    private List<String> getResort()
    {
        final List<String> lines = new ArrayList<>();
        new MaintenanceText(Strings.load(Game.createResources(), Strings.REFERENCE)).addResort(lines, season, resort);
        return lines;
    }

    /**
     * Test what is told of a lift until its overhaul is due, then late.
     */
    @Test
    void testLift()
    {
        final List<String> recent = getLift();
        while (!maintenance.isDue(resort, lift))
        {
            maintenance.pass(resort, index -> true, index -> 1);
        }
        final List<String> due = getLift();
        assertNotEquals(recent.get(1), due.get(1), "The overhaul is planned");
        while (maintenance.getDaysLeft(resort, lift) > -10)
        {
            maintenance.pass(resort, index -> true, index -> 1);
        }
        assertNotEquals(due.get(0).replaceAll("\\d", ""), getLift().get(0).replaceAll("\\d", ""));
    }

    /**
     * Test what is told of the resort: the overhauls, those the player forgets, and at most three broken lifts.
     */
    @Test
    void testResort()
    {
        assertTrue(getResort().isEmpty());
        while (!maintenance.isDue(resort, lift))
        {
            maintenance.pass(resort, index -> index == 0, index -> 1);
        }
        final List<String> planned = getResort();
        assertEquals(1, planned.size());
        season.toggle(Automation.OVERHAUL);
        assertEquals(1, getResort().size());
        assertNotEquals(planned, getResort());

        for (int day = 0; day < 5000; day++)
        {
            maintenance.breakDown(resort, day, index -> true);
        }
        assertEquals(5, getResort().size(), "Three lifts, the number of the others, and the overhauls");
        final MaintenanceText text = new MaintenanceText(Strings.load(Game.createResources(), Strings.REFERENCE));
        assertNotEquals(text.getRepair(1), text.getRepair(2));
    }
}
