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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.calendar.Rhythm;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.strings.Strings;
import com.b3dgs.snowcracy.weather.Weather;

/**
 * Test {@link Conditions}.
 */
final class ConditionsTest
{
    /** The game resources. */
    private final Resources resources = Game.createResources();
    /** The area. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** Its days. */
    private final Season season = TestArea.createSeason(map, true);
    /** The textures. */
    private final RecordingBackend renderer = new RecordingBackend();
    /** The line. */
    private final Conditions conditions = new Conditions(renderer.getTextureStore(),
                                                         Fonts.load(resources),
                                                         Strings.load(resources, Strings.REFERENCE));

    /**
     * Create the test.
     */
    ConditionsTest()
    {
        super();
    }

    /**
     * Test that the wind, the clouds, the fog and the skiers are those of the day, all the winter.
     */
    @Test
    void testWinter()
    {
        season.setSpeed(2);
        while (!season.isPaused())
        {
            season.update(0.2, false);
        }
        assertEquals(0, Conditions.countSkiers(season), "Nobody before the winter");
        conditions.measure(13);
        assertTrue(conditions.getWidth() > 0);
        int most = 0;
        boolean fog = false;
        for (int i = 0; i < 400; i++)
        {
            season.setSpeed(2);
            season.update(0.2, false);
            final Weather weather = season.getWeather(0);
            final int people = season.getVisitors().getSummary().getPeople();
            final boolean open = season.getOperation().countLifts() > 0 && season.getOperation().countRuns() > 0;
            assertEquals(open ? people : 0, Conditions.countSkiers(season));
            most = Math.max(most, Conditions.countSkiers(season));
            fog |= weather.getFog() > 0;
            final double wind = weather.getGusts(season.getTop().altitude());
            assertEquals(List.of(Math.round(wind) + " km/h",
                                 Math.round(100 * weather.sky().getClouds()) + " %",
                                 Math.round(100 * weather.getFog()) + " %",
                                 CardText.group(Conditions.countSkiers(season))),
                         conditions.getValues(season));
        }
        assertTrue(most > 100, most + " skiers");
        assertTrue(fog);
        conditions.close();
    }

    /**
     * Test that nobody skis at night, and that the visitors are still there.
     */
    @Test
    void testNight()
    {
        season.setSpeed(2);
        while (Conditions.countSkiers(season) == 0)
        {
            season.setSpeed(2);
            season.update(0.2, false);
        }
        season.setRhythm(Rhythm.DAY);
        while (!season.isNight())
        {
            season.setSpeed(2);
            season.update(0.2, false);
        }
        assertEquals(0, Conditions.countSkiers(season));
        assertTrue(season.getVisitors().getSummary().getPeople() > 0);
        conditions.close();
    }
}
