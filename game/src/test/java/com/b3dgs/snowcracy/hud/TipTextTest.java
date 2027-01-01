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
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.strings.Strings;

/**
 * Test {@link TipText}.
 */
final class TipTextTest
{
    /**
     * Load the texts of a language.
     * 
     * @param language The language.
     * @return The texts.
     */
    private static StringTable load(String language)
    {
        return Strings.load(Game.createResources(), language);
    }

    /**
     * Test that every button is explained in every language, with all its values.
     */
    @Test
    void testEveryButton()
    {
        final List<String> missing = new ArrayList<>();
        for (final String language : Strings.LANGUAGES)
        {
            final TipText text = new TipText(load(language));
            for (final Command command : Command.values())
            {
                final String told = text.get(command, false);
                if (told == null || told.isBlank() || told.contains("{"))
                {
                    missing.add(language + " " + command);
                }
            }
        }
        assertEquals(List.of(), missing);
    }

    /**
     * Test the button that goes back to the map, and the figures of a lift and of snow cannons.
     */
    @Test
    void testValues()
    {
        final TipText text = new TipText(load(Strings.REFERENCE));
        assertNotEquals(text.get(Command.TOWN, false), text.get(Command.TOWN, true));
        assertEquals(text.get(Command.SNOWPARK, true), text.get(Command.TOWN, true));
        assertEquals("T-bar lift. 1 200 people an hour, 3.0 m/s, 2 000 m long at most.",
                     text.get(Command.T_BAR, false));
        assertEquals("Makes snow from -3 °C down, in gusts under 35 km/h.", text.get(Command.LANCE, false));
        assertFalse(text.get(Command.SNOW_FACTORY, false).contains("°"));
    }

    /**
     * Test the line of the key.
     */
    @Test
    void testKey()
    {
        final TipText text = new TipText(load("fr"));
        assertNull(text.getKeyLine(Command.LIFT));
        text.setKeys(command -> command == Command.LIFT ? "L" : null);
        assertEquals("Touche : L", text.getKeyLine(Command.LIFT));
        assertNull(text.getKeyLine(Command.RUN));
    }

    /**
     * Test that there is a reason for each button that can do nothing.
     */
    @Test
    void testReasons()
    {
        final StringTable strings = load(Strings.REFERENCE);
        final Season season = TestArea.createSeason(TestArea.create(Start.EMPTY), false);
        final TipText text = new TipText(strings);
        for (final Command command : Command.values())
        {
            assertFalse(text.getReason(command, season, false).isBlank(), command.name());
        }
        assertEquals(strings.get("status.kept"), text.getReason(Command.REMOVE, season, true));
        assertEquals(strings.get("tip.off.nothing"), text.getReason(Command.REMOVE, season, false));
        assertEquals(strings.get("access.problem.empty"), text.getReason(Command.SHUTTLES_LESS, season, false));
        assertEquals(strings.get(RoadText.getProblem(Command.VALLEY_LESS, season)),
                     text.getReason(Command.VALLEY_LESS, season, false));
        assertEquals(strings.get("problem.money"), text.getReason(Command.GROOMER_BUY, season, false));
        while (season.getOperation().getCare().getFleet().buy())
        {
            // Until the garage is full.
        }
        assertEquals(strings.get("town.groomers_full"), text.getReason(Command.GROOMER_BUY, season, false));
        assertTrue(strings.has(RoadText.getProblem(Command.HEIGHTS_MORE, season)));
        assertTrue(strings.has(RoadText.getProblem(Command.HEIGHTS_LESS, season)));
        assertTrue(strings.has(RoadText.getProblem(Command.VALLEY_MORE, season)));
    }
}
