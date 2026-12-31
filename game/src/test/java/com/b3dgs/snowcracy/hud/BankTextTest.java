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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.goals.Goal;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.overlay.Caption;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.strings.Strings;

/**
 * Test {@link BankText} and {@link StampText}.
 */
final class BankTextTest
{
    /** A part of a day at the highest speed, in seconds. */
    private static final double STEP = 0.4;
    /** The size of the letters. */
    private static final int SIZE = 16;

    /** The area with a resort. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** Its days. */
    private final Season season = TestArea.createSeason(map, true);

    /**
     * Create the test.
     */
    BankTextTest()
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
     * Get what is told on the page of the resort, in each language, each text complete.
     * 
     * @return The lines in the reference language.
     */
    private List<String> tell()
    {
        final List<String> told = new ArrayList<>();
        for (final String language : Strings.LANGUAGES)
        {
            final StringTable strings = Strings.load(Game.createResources(), language);
            final BankText text = new BankText(strings, new SeasonText(strings));
            final List<String> lines = new ArrayList<>();
            text.addStamp(lines, season);
            text.addLoan(lines, season);
            text.addStamps(lines, season);
            lines.forEach(line -> assertFalse(line.contains("{"), line));
            if (language.equals(Strings.REFERENCE))
            {
                told.addAll(lines);
            }
        }
        return told;
    }

    /**
     * Test what is told in debt, under the money too, then once it is too late.
     */
    @Test
    void testDebt()
    {
        final StringTable strings = Strings.load(Game.createResources(), Strings.REFERENCE);
        final SeasonText days = new SeasonText(strings);
        assertEquals(2, tell().size());
        assertNull(BankText.getLastDay(season));
        TestArea.setCash(season, -1_000_000);
        run();
        assertEquals(4, tell().size());
        final String day = days.getDay(BankText.getLastDay(season).getDayOfYear());
        assertTrue(tell().get(0).contains(day));
        assertTrue(days.getMoney(season, map.getEditor().getResort()).toString().contains(day));
        TestArea.lose(season);
        assertNull(BankText.getLastDay(season));
        assertTrue(tell().contains(strings.get("notice.bankrupt")));
        assertTrue(tell().contains(strings.get("notice.over")));
        assertFalse(tell().contains(strings.get("hint.stamps")));
    }

    /**
     * Test that the booklet has room for each goal in each language, and never shows a goal reached before it is.
     */
    @Test
    void testStamps()
    {
        final Fonts fonts = Fonts.load(Game.createResources());
        run();
        run();
        for (final String language : Strings.LANGUAGES)
        {
            final StampText text = new StampText(Strings.load(Game.createResources(), language));
            final double widest = Caption.getWidth(fonts, text.getWidest(), SIZE);
            for (final Goal goal : Goal.values())
            {
                final List<String> lines = text.getLines(season.getGoals(), goal);
                assertEquals(2, lines.size());
                assertFalse(lines.get(1).contains("{"), lines.get(1));
                assertTrue(Caption.getWidth(fonts, lines, SIZE) <= widest, language + ' ' + goal);
            }
            assertTrue(text.getTitle(season.getGoals()).endsWith(Integer.toString(season.getGoals().count())));
            assertNotEquals(text.getNote(false), text.getNote(true));
        }
    }
}
