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

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.staff.Trade;
import com.b3dgs.snowcracy.strings.Strings;

/**
 * Test {@link StaffCardText}.
 */
final class StaffCardTextTest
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
    StaffCardTextTest()
    {
        super();
    }

    /**
     * Test that everybody is on a page, those who are off first, and that every text has its room.
     * 
     * @param language The language.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "en", "de", "es", "fr", "it", "pt"
    })
    void testPages(String language)
    {
        final StaffCardText text = new StaffCardText(Strings.load(Game.createResources(), language));
        text.read(season);
        assertEquals(StaffCardText.HEAD + StaffCardText.ROWS, text.getNames().size());
        assertTrue(text.getGauges().isEmpty(), "Nobody before the first winter");
        assertFalse(text.canTurn(1));
        final String none = text.getTitle();

        season.setSpeed(2);
        while (season.getStaff().getAway(Trade.CREW) == 0)
        {
            season.setSpeed(2);
            season.update(STEP, true);
        }
        text.read(season);
        assertNotEquals(none, text.getTitle());
        assertFalse(text.canTurn(-1));
        final List<String> met = new ArrayList<>();
        final int people = season.getStaff().getPeople().size();
        final String off = text.getDays().get(StaffCardText.HEAD);
        final String working = text.getDays().get(StaffCardText.HEAD + StaffCardText.ROWS - 1);
        assertNotEquals(off, working);
        do
        {
            text.read(season);
            assertEquals(StaffCardText.HEAD + StaffCardText.ROWS, text.getNames().size());
            assertEquals(text.getGauges().size(), text.getPays().size() - 1);
            final List<String> names = text.getNames();
            names.subList(StaffCardText.HEAD, names.size()).stream().filter(name -> !name.isEmpty()).forEach(met::add);
            assertTrue(text.getWidestDays().containsAll(text.getDays().subList(StaffCardText.HEAD, text.getDays().size())));
            text.turn(1);
        }
        while (text.canTurn(1));
        text.read(season);
        met.addAll(text.getNames().subList(StaffCardText.HEAD, text.getNames().size()));
        met.removeIf(String::isEmpty);
        assertEquals(people, met.size());
    }
}
