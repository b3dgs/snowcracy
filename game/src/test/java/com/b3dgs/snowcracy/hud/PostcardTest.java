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
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.events.EventType;
import com.b3dgs.snowcracy.events.Events;
import com.b3dgs.snowcracy.events.Phase;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.strings.Strings;

/**
 * Tests the postcard of what happens.
 */
final class PostcardTest
{
    /** The size of the letters. */
    private static final int LETTER = 13;
    /** The room under the buttons of a usual frame. */
    private static final Postcard.Room ROOM = new Postcard.Room(20, 200, 1050, 600, 800);
    /** A room where only the strip fits. */
    private static final Postcard.Room SMALL = new Postcard.Room(20, 200, 1050, 260, 800);
    /** What happens. */
    private static final Events EVENTS = TestArea.createSeason(TestArea.create(Start.DEVELOPED), true).getEvents();

    /** The game resources. */
    private final Resources resources = Game.createResources();
    /** The renderer. */
    private final RecordingBackend renderer = new RecordingBackend();
    /** The fonts. */
    private final Fonts fonts = Fonts.load(resources);

    /**
     * Create the test.
     */
    PostcardTest()
    {
        super();
    }

    /**
     * Create the card.
     * 
     * @param strings The texts.
     * @return The card.
     */
    private Postcard create(StringTable strings)
    {
        return new Postcard(resources, renderer.getTextureStore(), fonts, strings, new Icons(resources));
    }

    /**
     * Let something happen.
     * 
     * @param type The event.
     * @param phase How far it is.
     * @param asking Whether the player can answer.
     * @param other Whether it takes its other way.
     */
    private void happen(EventType type, Phase phase, boolean asking, boolean other)
    {
        final StateWriter writer = new StateWriter();
        writer.put("type", type);
        writer.put("phase", phase);
        writer.put("left", 1);
        writer.put("length", 9);
        writer.put("asking", asking);
        writer.put("other", other);
        EVENTS.read(new StateReader(new JsonReader().read(writer.end(), "test").asObject()));
    }

    /**
     * Find what the card asks anywhere in the frame.
     * 
     * @param card The card.
     * @return The commands.
     */
    private static Set<Command> findAll(Postcard card)
    {
        final Set<Command> found = EnumSet.noneOf(Command.class);
        for (int x = 0; x < 1280; x += 8)
        {
            for (int y = 0; y < 800; y += 8)
            {
                final Command command = card.find(x, y);
                if (command != null)
                {
                    found.add(command);
                }
            }
        }
        return found;
    }

    /**
     * Test that a card opens on what is new, asks, folds and opens again.
     */
    @Test
    void testFold()
    {
        final Postcard card = create(Strings.load(resources, Strings.REFERENCE));
        EVENTS.read(new StateReader(new JsonReader().read(new StateWriter().end(), "test").asObject()));
        card.show(EVENTS, LETTER);
        card.setPlace(ROOM, true);
        assertEquals(Set.of(), findAll(card));
        assertEquals(0, card.getBottom());

        happen(EventType.STRIKE, Phase.RUNNING, true, false);
        card.show(EVENTS, LETTER);
        card.setPlace(ROOM, true);
        final Set<Command> all = EnumSet.of(Command.EVENT_ACT, Command.EVENT_LEAVE, Command.EVENT_FOLD);
        assertEquals(all, findAll(card));
        final double bottom = card.getBottom();
        assertTrue(bottom <= ROOM.bottom());

        card.toggle();
        card.setPlace(ROOM, true);
        assertEquals(Set.of(Command.EVENT_FOLD), findAll(card));
        assertTrue(card.getBottom() < bottom);
        card.toggle();
        card.setPlace(ROOM, true);
        assertEquals(all, findAll(card));
        card.setPlace(ROOM, false);
        assertEquals(Set.of(Command.EVENT_FOLD), findAll(card), "The map is needed for something else");

        happen(EventType.STRIKE, Phase.RUNNING, false, false);
        card.show(EVENTS, LETTER);
        card.setPlace(ROOM, true);
        assertEquals(Set.of(Command.EVENT_FOLD), findAll(card));
        card.close();
    }

    /**
     * Test that the card never covers the buttons by itself, and that the player can still open it.
     */
    @Test
    void testSmallRoom()
    {
        final Postcard card = create(Strings.load(resources, Strings.REFERENCE));
        happen(EventType.RACE, Phase.OFFERED, true, false);
        card.show(EVENTS, LETTER);
        card.setPlace(SMALL, true);
        assertEquals(Set.of(Command.EVENT_FOLD), findAll(card));
        assertTrue(card.getBottom() > 0);
        card.toggle();
        card.setPlace(SMALL, true);
        assertTrue(findAll(card).contains(Command.EVENT_ACT));
        assertEquals(0, card.getBottom(), "It is over everything");
        card.toggle();
        card.setPlace(new Postcard.Room(20, 200, 1050, 210, 800), true);
        assertEquals(Set.of(), findAll(card));
        card.close();
    }

    /**
     * Test that an event has its picture and its texts in all its states.
     * 
     * @param type The event.
     */
    @ParameterizedTest
    @EnumSource(EventType.class)
    void testStates(EventType type)
    {
        final Postcard card = create(Strings.load(resources, Strings.REFERENCE));
        final EventText text = new EventText(Strings.load(resources, Strings.REFERENCE));
        final CommandBuffer commands = new CommandBuffer(1280, 800, 4096);
        try (Shapes shapes = new Shapes(renderer.getTextureStore()))
        {
            for (final Phase phase : type.isOffer() ? Phase.values() : new Phase[] {Phase.RUNNING})
            {
                for (int i = 0; i < 4; i++)
                {
                    final boolean good = type == EventType.VIDEO || type == EventType.GRANT;
                    final boolean asking = i % 2 == 0 && !good && (phase == Phase.OFFERED || !type.isOffer());
                    happen(type, phase, asking, i > 1 && phase == Phase.RUNNING && !good);
                    card.show(EVENTS, LETTER);
                    card.setPlace(ROOM, true);
                    final int before = commands.size();
                    card.draw(commands, shapes, new Hover());
                    assertTrue(commands.size() > before);
                    assertFalse(text.getBody(EVENTS).contains("{"));
                    assertTrue(text.getBodies().contains(text.getBody(EVENTS)) || EVENTS.getGain() > 0);
                }
            }
        }
        card.close();
    }

    /**
     * Test that the card fits under the buttons of a usual frame in every language.
     * 
     * @param language The language.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "en", "fr", "es", "de", "pt", "it"
    })
    void testLanguages(String language)
    {
        final Postcard card = create(Strings.load(resources, language));
        happen(EventType.ENERGY, Phase.RUNNING, true, false);
        card.show(EVENTS, LETTER);
        card.setPlace(ROOM, true);
        assertTrue(findAll(card).contains(Command.EVENT_ACT));
        assertTrue(card.getBottom() - ROOM.top() < 260, () -> language + " " + card.getBottom());
        card.close();
    }
}
