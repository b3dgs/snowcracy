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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.difficulty.Weight;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.operation.Automation;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.season.SeasonRules;
import com.b3dgs.snowcracy.strings.Strings;

/**
 * Test {@link StaffText}.
 */
final class StaffTextTest
{
    /** A part of a day at the highest speed, in seconds. */
    private static final double STEP = 0.4;

    /** The area with a resort. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** Its days, where every winter but the first one has few workers. */
    private final Season season = new Season(SeasonRules.load(Game.createResources())
                                                        .weigh(new Difficulty(Map.of(Weight.HIRING, 300))),
                                             map.getTerrain(),
                                             map.getEditor(),
                                             1);

    /**
     * Create the test.
     */
    StaffTextTest()
    {
        super();
    }

    /**
     * Let the time run until it stops by itself.
     */
    private void run()
    {
        season.setSpeed(2);
        while (!season.isPaused())
        {
            season.update(STEP, true);
        }
    }

    /**
     * Count what is told, in each language, each text complete.
     * 
     * @param told Adds the lines.
     * @return The count of lines.
     */
    private static int count(BiConsumer<StaffText, List<String>> told)
    {
        int count = 0;
        for (final String language : Strings.LANGUAGES)
        {
            final List<String> lines = new ArrayList<>();
            told.accept(new StaffText(Strings.load(Game.createResources(), language)), lines);
            lines.forEach(line -> assertFalse(line.contains("{"), line));
            count = lines.size();
        }
        return count;
    }

    /**
     * Test that nothing is told when all goes well, then the coming winter, then who is missing.
     */
    @Test
    void testResort()
    {
        assertEquals(0, count((text, lines) -> text.addResort(lines, season)));
        run();
        assertEquals(1, count((text, lines) -> text.addStart(lines, season)));
        assertEquals(0, count((text, lines) -> text.addResort(lines, season)));
        run();
        assertEquals(1, count((text, lines) -> text.addResort(lines, season)));

        season.toggle(Automation.HIRING);
        season.getStaff().changePay(-100);
        run();
        season.setSpeed(2);
        while (season.getOperation().countUnstaffed() == 0)
        {
            season.update(STEP, true);
        }
        assertEquals(2, count((text, lines) -> text.addResort(lines, season)));
    }

    /**
     * Test that the pay is told once the player chooses it.
     */
    @Test
    void testPay()
    {
        assertEquals(0, count((text, lines) -> text.addPay(lines, season)));
        season.toggle(Automation.HIRING);
        assertTrue(count((text, lines) -> text.addPay(lines, season)) > 0);
    }
}
