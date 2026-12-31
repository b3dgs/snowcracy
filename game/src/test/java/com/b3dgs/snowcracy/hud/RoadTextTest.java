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
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.road.CarPark;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.strings.Strings;

/**
 * Test {@link RoadText} and {@link RoadCardText}.
 */
final class RoadTextTest
{
    /** A part of a day at the highest speed, in seconds. */
    private static final double STEP = 0.4;

    /** The area with a resort. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** Its days. */
    private final Season season = TestArea.createSeason(map, true);

    /**
     * Create the test.
     */
    RoadTextTest()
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
     * Get what the news of the day tell, in each language, each text complete.
     * 
     * @return The count of lines.
     */
    private int countNews()
    {
        int count = 0;
        for (final String language : Strings.LANGUAGES)
        {
            final List<String> lines = new ArrayList<>();
            new RoadText(Strings.load(Game.createResources(), language)).addResort(lines, season);
            lines.forEach(line -> assertFalse(line.contains("{"), line));
            count = lines.size();
        }
        return count;
    }

    /**
     * Read the card in each language, each text complete.
     * 
     * @return The card in the last one.
     */
    private RoadCardText read()
    {
        RoadCardText card = null;
        for (final String language : Strings.LANGUAGES)
        {
            final StringTable strings = Strings.load(Game.createResources(), language);
            card = new RoadCardText(strings);
            card.read(season);
            final List<String> lines = new ArrayList<>(card.getNotes());
            lines.add(card.getTitle());
            final List<String> page = new ArrayList<>();
            new RoadText(strings).addAccess(page, season);
            lines.addAll(page);
            for (int i = 0; i < RoadCardText.PLACES; i++)
            {
                lines.addAll(card.getPlace(i));
            }
            lines.addAll(card.getWidestPlaces());
            lines.forEach(line -> assertFalse(line.contains("{"), line));
            lines.forEach(line -> assertFalse(line.startsWith("access."), line));
        }
        return card;
    }

    /**
     * Test that nothing is told out of the winter, and that a crowded day is told.
     */
    @Test
    void testNews()
    {
        assertEquals(0, countNews());
        run();
        season.setSpeed(2);
        while (season.getRoad().getDay().turned() == 0)
        {
            season.update(STEP, true);
        }
        assertTrue(countNews() >= 2);
    }

    /**
     * Test the card with and without a car park away from the town, and what the buttons can do.
     */
    @Test
    void testCard()
    {
        RoadCardText card = read();
        assertEquals(2, card.getPlace(0).size());
        assertTrue(card.getUse(0) < 0);
        assertEquals(0, card.getUse(1));
        assertFalse(RoadText.canChange(Command.VALLEY_LESS, season));
        assertFalse(RoadText.canChange(Command.HEIGHTS_LESS, season));
        assertTrue(RoadText.canChange(Command.VALLEY_MORE, season));
        assertTrue(RoadText.canChange(Command.HEIGHTS_MORE, season));
        assertFalse(RoadText.canChange(Command.SHUTTLES_LESS, season));
        assertTrue(RoadText.canChange(Command.SHUTTLES_MORE, season));

        season.getRoad().change(CarPark.VALLEY, 2);
        card = read();
        assertEquals(3, card.getPlace(0).size());
        assertTrue(RoadText.canChange(Command.VALLEY_LESS, season));
        run();
        card = read();
        assertEquals(2, card.getPlace(0).size());
        assertEquals(0, card.getUse(0));
        season.setSpeed(2);
        while (season.getRoad().getDay().valley() == 0)
        {
            season.update(STEP, true);
        }
        assertTrue(read().getUse(0) > 0);
    }
}
