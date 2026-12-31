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

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.strings.Strings;
import com.b3dgs.snowcracy.visitors.Party;
import com.b3dgs.snowcracy.visitors.PartyKind;

/**
 * Test {@link VisitorCard} and {@link VisitorText}.
 */
final class VisitorCardTest
{
    /** The width of the display. */
    private static final int WIDTH = 1280;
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
     * Create the test, on a day of the winter with many visitors.
     */
    VisitorCardTest()
    {
        super();
        season.setSpeed(2);
        while (season.getVisitors().getSummary().getPeople() < 2000)
        {
            if (season.isPaused())
            {
                season.togglePause();
            }
            season.update(DAY, false);
        }
    }

    /**
     * Check that texts are complete.
     * 
     * @param text The texts.
     */
    private static void check(VisitorText text)
    {
        assertEquals(text.getNames().size(), text.getValues().size());
        assertFalse(text.getTitle().contains("{"), text.getTitle());
        for (final List<String> lines : List.of(text.getNames(), text.getValues(), text.getNotes()))
        {
            for (final String line : lines)
            {
                assertFalse(line.isBlank());
                assertFalse(line.contains("{"), line);
            }
        }
    }

    /**
     * Test that the texts are complete in each language, for all the visitors and for each kind of party.
     */
    @Test
    void testText()
    {
        final Set<ResourceKey> pictures = new HashSet<>();
        for (final String language : Strings.LANGUAGES)
        {
            final VisitorText text = new VisitorText(Strings.load(resources, language));
            text.read(season);
            check(text);
            assertEquals(2, text.getNotes().size());
            assertTrue(text.getSatisfaction() > 0);
            pictures.add(text.getPicture());
            for (final Party party : season.getVisitors().getParties())
            {
                text.read(party, season.getRules().visitors().school());
                check(text);
                pictures.add(text.getPicture());
            }
        }
        assertEquals(PartyKind.values().length + 2, pictures.size());
        final PixelBuffer first = CardPictures.read(resources, pictures.iterator().next());
        for (final ResourceKey file : pictures)
        {
            final PixelBuffer picture = CardPictures.read(resources, file);
            assertEquals(first.getWidth(), picture.getWidth());
            assertEquals(first.getHeight(), picture.getHeight());
        }
    }

    /**
     * Test that the width never changes, in each language.
     */
    @Test
    void testWidth()
    {
        final Fonts fonts = Fonts.load(resources);
        for (final String language : Strings.LANGUAGES)
        {
            final StringTable strings = Strings.load(resources, language);
            final RecordingBackend renderer = new RecordingBackend();
            final VisitorCard card = new VisitorCard(resources, renderer.getTextureStore(), fonts, strings);
            card.show(season, null, SIZE);
            final double width = card.getWidth();
            final List<Party> parties = season.getVisitors().getParties();
            for (int i = 0; i < parties.size(); i++)
            {
                card.show(season, parties.get(i), SIZE);
                assertEquals(width, card.getWidth(), language);
            }
            card.close();
        }
    }

    /**
     * Test that the card stands under the tools when there is room, else beside them, and that it is hidden.
     */
    @Test
    void testPlace()
    {
        final RecordingBackend renderer = new RecordingBackend();
        final StringTable strings = Strings.load(resources, Strings.REFERENCE);
        final VisitorCard card = new VisitorCard(resources,
                                                 renderer.getTextureStore(),
                                                 Fonts.load(resources),
                                                 strings);
        assertFalse(card.isShown());
        card.show(season, null, SIZE);
        card.setPlace(WIDTH, 100, 900, 800);
        assertTrue(card.contains(WIDTH - 1.0, 101));
        assertFalse(card.contains(WIDTH - 1.0, 99));

        card.show(season, null, SIZE);
        card.setPlace(WIDTH, 300, 900, 800);
        assertFalse(card.contains(WIDTH - 1.0, 310), "It keeps its picture beside the tools");
        assertTrue(card.contains(899, 290));

        card.show(season, null, SIZE);
        card.setPlace(WIDTH, 300, 900, 320);
        assertFalse(card.contains(WIDTH - 1.0, 310));
        assertTrue(card.contains(899, 310));
        card.hide();
        assertFalse(card.contains(899, 310));
        card.close();
    }
}
