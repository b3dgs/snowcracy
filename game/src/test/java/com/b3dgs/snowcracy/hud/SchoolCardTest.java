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

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.strings.Strings;

/**
 * Test {@link SchoolCard} and {@link SchoolText}.
 */
final class SchoolCardTest
{
    /** The width of the display. */
    private static final int WIDTH = 1280;
    /** The height of the display. */
    private static final int HEIGHT = 720;
    /** The size of the letters. */
    private static final int SIZE = 13;
    /** Longer than any day at the highest speed, in seconds. */
    private static final double DAY = 0.2;

    /** The resources. */
    private final Resources resources = Game.createResources();
    /** The area. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** Its days. */
    private final Season season = TestArea.createSeason(map, true);

    /**
     * Create the test.
     */
    SchoolCardTest()
    {
        super();
        season.setSpeed(2);
    }

    /**
     * Let the days go until some badges are earned.
     */
    private void learn()
    {
        while (season.getVisitors().getBadges().count() < 100)
        {
            if (season.isPaused())
            {
                season.togglePause();
            }
            season.update(DAY, false);
        }
    }

    /**
     * Test that the texts are complete in each language, before the winter and during it.
     */
    @Test
    void testText()
    {
        final List<SchoolText> texts = new ArrayList<>();
        for (final String language : Strings.LANGUAGES)
        {
            texts.add(new SchoolText(Strings.load(resources, language)));
        }
        texts.forEach(text -> assertTrue(text.getSentences().contains(text.getNote(season))));
        learn();
        for (final SchoolText text : texts)
        {
            assertEquals(text.getNames().size(), text.getFigures(season).size());
            final List<String> all = new ArrayList<>(text.getNames());
            all.addAll(text.getFigures(season));
            all.addAll(text.getSentences());
            all.add(text.getNote(season));
            for (final String line : all)
            {
                assertFalse(line.isBlank());
                assertFalse(line.contains("{"), line);
            }
        }
    }

    /**
     * Test that the board has always the same place, and that it is hidden.
     */
    @Test
    void testPlace()
    {
        final Fonts fonts = Fonts.load(resources);
        final List<SchoolCard> cards = new ArrayList<>();
        final List<Double> lefts = new ArrayList<>();
        final RecordingBackend renderer = new RecordingBackend();
        for (final String language : Strings.LANGUAGES)
        {
            final StringTable strings = Strings.load(resources, language);
            final SchoolCard card = new SchoolCard(resources, renderer.getTextureStore(), fonts, strings);
            assertFalse(card.isShown());
            card.show(season, SIZE);
            card.setPlace(WIDTH, 100, 1000, HEIGHT);
            assertTrue(card.getLeft() > 0, language);
            assertTrue(card.contains(card.getLeft() + 1, 101), language);
            cards.add(card);
            lefts.add(Double.valueOf(card.getLeft()));
        }
        learn();
        for (int i = 0; i < cards.size(); i++)
        {
            final SchoolCard card = cards.get(i);
            card.show(season, SIZE);
            card.setPlace(WIDTH, 100, 1000, HEIGHT);
            assertEquals(lefts.get(i).doubleValue(), card.getLeft());
            card.hide();
            assertFalse(card.contains(card.getLeft() + 1, 101));
            card.close();
        }
    }

    /**
     * Test that the badges of both ages are drawn, and nothing once hidden.
     */
    @Test
    void testDraw()
    {
        final RecordingBackend renderer = new RecordingBackend();
        final StringTable strings = Strings.load(resources, Strings.REFERENCE);
        final SchoolCard card = new SchoolCard(resources, renderer.getTextureStore(), Fonts.load(resources), strings);
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 256);
        try (Shapes shapes = new Shapes(renderer.getTextureStore()))
        {
            card.draw(commands, shapes);
            assertEquals(0, commands.size());
            learn();
            card.show(season, SIZE);
            card.setPlace(WIDTH, 100, 1000, HEIGHT);
            card.draw(commands, shapes);
            assertTrue(commands.size() > 20, () -> commands.size() + " drawn");
        }
        card.close();
    }
}
