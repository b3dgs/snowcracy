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

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.economy.Entry;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.strings.Strings;

/**
 * Test {@link BudgetCard} and {@link BudgetText}.
 */
final class BudgetCardTest
{
    /** The size of the letters. */
    private static final int SIZE = 16;
    /** The width of the display. */
    private static final int WIDTH = 1280;

    /** The resources of the game. */
    private final Resources resources = Game.createResources();
    /** An area with a resort. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** What is planned. */
    private final Resort plan = map.getEditor().getResort();

    /**
     * Create the test.
     */
    BudgetCardTest()
    {
        super();
    }

    /**
     * Let the time run until it stops by itself.
     * 
     * @param season The days.
     */
    private static void run(Season season)
    {
        season.setSpeed(2);
        while (!season.isPaused())
        {
            season.update(1, false);
        }
    }

    /**
     * Test that the card has room for all it shows in each language, in money and in debt, and keeps its width.
     */
    @Test
    void testWidth()
    {
        final Season rich = TestArea.createSeason(map, true);
        final Season poor = TestArea.createSeason(map, false);
        run(poor);
        assertTrue(poor.getBudget().getCash() < 0);
        final Fonts fonts = Fonts.load(resources);
        for (final String language : Strings.LANGUAGES)
        {
            final StringTable strings = Strings.load(resources, language);
            final RecordingBackend renderer = new RecordingBackend();
            final BudgetCard card = new BudgetCard(renderer.getTextureStore(), fonts, strings);
            card.show(rich, plan, SIZE);
            final double width = card.getWidth();
            assertTrue(card.getLeast() <= width, language);
            card.show(poor, plan, SIZE);
            assertEquals(width, card.getWidth(), language);
            assertTrue(card.getLeast() <= width, language);
            card.close();
        }
    }

    /**
     * Test that what goes is negative, and that the accounts have a figure for each name.
     */
    @Test
    void testText()
    {
        final Season season = TestArea.createSeason(map, false);
        final BudgetText text = new BudgetText(Strings.load(resources, Strings.REFERENCE));
        text.read(season, plan);
        final int figures = text.getNames().size();
        assertEquals(CardText.NONE, text.getLast().get(1));
        final String note = text.getNote();
        run(season);
        text.read(season, plan);
        assertNotEquals(note, text.getNote());
        assertEquals(figures, text.getCurrent().size());
        assertEquals(figures, text.getLast().size());
        assertTrue(text.getToday().get(0).startsWith("-"));
        assertTrue(text.getCurrent().get(Entry.WORKS.ordinal() + 1).startsWith("-"));
        assertEquals("-123 456", CardText.group(-123_456));
        assertEquals("-1 234 567", CardText.group(-1_234_567));
    }

    /**
     * Test that a display too small for all the lines has only those where something came or went, and the result.
     */
    @Test
    void testSmall()
    {
        final Season season = TestArea.createSeason(map, false);
        run(season);
        final BudgetText text = new BudgetText(Strings.load(resources, Strings.REFERENCE));
        text.read(season, plan);
        final List<String> names = text.getUsed(text.getNames());
        final List<String> figures = text.getUsed(text.getCurrent());
        assertEquals(names.size(), figures.size());
        assertTrue(names.size() < text.getNames().size());
        assertEquals(text.getCurrent().get(text.getCurrent().size() - 1), figures.get(figures.size() - 1));

        final BudgetCard card = new BudgetCard(new RecordingBackend().getTextureStore(),
                                               Fonts.load(resources),
                                               Strings.load(resources, Strings.REFERENCE));
        for (int i = 0; i < 2; i++)
        {
            card.show(season, plan, SIZE);
            card.setPlace(WIDTH, 0, 900, 900);
            assertTrue(card.contains(WIDTH - 1.0, 500));
            card.show(season, plan, SIZE);
            card.setPlace(WIDTH, 0, 900, 480);
            assertFalse(card.contains(WIDTH - 1.0, 479));
        }
        card.close();
    }

    /**
     * Test that the card stands under the tools when there is room, else beside them, and that it is hidden.
     */
    @Test
    void testPlace()
    {
        final BudgetCard card = new BudgetCard(new RecordingBackend().getTextureStore(),
                                               Fonts.load(resources),
                                               Strings.load(resources, Strings.REFERENCE));
        final Season season = TestArea.createSeason(map, true);
        card.show(season, plan, SIZE);
        card.setPlace(WIDTH, 100, 900, 900);
        assertTrue(card.contains(WIDTH - 1.0, 101));
        assertFalse(card.contains(WIDTH - 1.0, 99));
        card.setPlace(WIDTH, 300, 900, 320);
        assertFalse(card.contains(WIDTH - 1.0, 310));
        assertTrue(card.contains(899, 310));
        card.hide();
        assertFalse(card.contains(899, 310));
        card.close();
    }
}
