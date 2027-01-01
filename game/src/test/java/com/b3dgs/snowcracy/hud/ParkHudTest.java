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

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.audio.Volumes;
import com.b3dgs.snowcracy.calendar.Rhythm;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.snowpark.Feature;
import com.b3dgs.snowcracy.snowpark.ParkEditor;
import com.b3dgs.snowcracy.snowpark.ParkPlanning;
import com.b3dgs.snowcracy.snowpark.TestPark;
import com.b3dgs.snowcracy.strings.Strings;

/**
 * Test {@link ParkHud}, {@link ParkCardText} and {@link ParkText}.
 */
final class ParkHudTest
{
    /** The width of the frame. */
    private static final int WIDTH = 1600;
    /** The height of the frame. */
    private static final int HEIGHT = 900;
    /** The size of the letters. */
    private static final int SIZE = 16;

    /** The resources of the game. */
    private final Resources resources = Game.createResources();
    /** The fonts. */
    private final Fonts fonts = Fonts.load(resources);
    /** The area. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** What is planned on the mountain. */
    private final Resort resort = map.getEditor().getResort();
    /** Its days. */
    private final Season season = TestArea.createSeason(map, true);
    /** The snowpark. */
    private final ParkEditor park = season.getPark().getEditor();
    /** What the player does. */
    private final ParkPlanning planning = new ParkPlanning(park);

    /**
     * Create the test.
     */
    ParkHudTest()
    {
        super();
        TestPark.fill(park, resort);
        season.refresh();
    }

    /**
     * Find the buttons of the whole frame.
     * 
     * @param hud The buttons.
     * @return Their commands.
     */
    private static Set<Command> findAll(ParkHud hud)
    {
        final Set<Command> found = EnumSet.noneOf(Command.class);
        for (int i = 0; i < WIDTH / 10 * (HEIGHT / 10); i++)
        {
            final Command command = hud.find(i % (WIDTH / 10) * 10, i / (WIDTH / 10) * 10);
            if (command != null)
            {
                found.add(command);
            }
        }
        return found;
    }

    /**
     * Test that all the tools and features can be pressed, while one is placed too.
     */
    @Test
    void testButtons()
    {
        final ParkHud hud = new ParkHud(resources,
                                        new RecordingBackend().getTextureStore(),
                                        fonts,
                                        Strings.load(resources, Strings.REFERENCE),
                                        new Volumes(),
                                        true);
        hud.setFrame(WIDTH, HEIGHT);
        hud.setTime(600, 700);
        season.setRhythm(Rhythm.DAY);
        hud.show(planning, season, resort, null, null);
        final Set<Command> expected = EnumSet.copyOf(Command.getParkTools(true));
        expected.addAll(Command.FEATURES);
        expected.addAll(Command.SPEEDS);
        expected.addAll(Command.RHYTHMS);
        expected.addAll(EnumSet.of(Command.CLOSER, Command.FARTHER));
        assertEquals(expected, findAll(hud));
        planning.choose(Feature.HALFPIPE);
        hud.show(planning, season, resort, null, null);
        assertEquals(expected, findAll(hud));
        assertFalse(hud.contains(WIDTH / 2.0, HEIGHT / 2.0));
        hud.close();
    }

    /**
     * Test that the card has one size with room for all it shows in each language, for the park and each feature.
     */
    @Test
    void testCard()
    {
        for (final String language : Strings.LANGUAGES)
        {
            final StringTable strings = Strings.load(resources, language);
            final ParkCardText text = new ParkCardText(strings);
            final FigureCard card = new FigureCard(new RecordingBackend().getTextureStore(), fonts, text);
            text.read(planning, season);
            card.show(SIZE);
            final double width = card.getWidth();
            assertTrue(card.getLeast() <= width, language);
            for (final Feature feature : Feature.values())
            {
                planning.choose(feature);
                text.read(planning, season);
                card.show(SIZE);
                assertEquals(width, card.getWidth());
                assertTrue(card.getLeast() <= width, language + feature);
            }
            planning.cancel();
            planning.move(9, 7);
            planning.click();
            text.read(planning, season);
            card.show(SIZE);
            assertTrue(card.getLeast() <= width, language);
            planning.cancel();
            card.close();
        }
    }

    /**
     * Test that the panel says what to do next, then why a feature cannot be placed.
     */
    @Test
    void testText()
    {
        final StringTable strings = Strings.load(resources, Strings.REFERENCE);
        final ParkText text = new ParkText(strings);
        assertTrue(text.getLines(planning, season, resort, null).contains(strings.get("hint.park")));
        planning.choose(Feature.BOX);
        assertEquals(List.of(strings.get("hint.park_build")), text.getLines(planning, season, resort, null));
        planning.move(9, 7);
        assertEquals(List.of(strings.get("hint.park_build"), strings.get("park.problem_occupied")),
                     text.getLines(planning, season, resort, null));
    }
}
