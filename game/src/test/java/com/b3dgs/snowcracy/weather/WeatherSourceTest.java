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
package com.b3dgs.snowcracy.weather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.season.SeasonRules;
import com.b3dgs.snowcracy.terrain.Exposure;

/**
 * Test {@link WeatherSource} with the climate of the game.
 */
final class WeatherSourceTest
{
    /** The first of September. */
    private static final int SEPTEMBER = 243;
    /** The days before the winter. */
    private static final int AUTUMN = 91;
    /** The days of the winter. */
    private static final int WINTER = 146;
    /** The winters of the checks. */
    private static final int COUNT = 40;

    /** The climate of the game. */
    private final Climate climate = SeasonRules.load(Game.createResources()).climate();

    /**
     * Create the test.
     */
    WeatherSourceTest()
    {
        super();
    }

    /**
     * Get the weather of the days from the first of September.
     * 
     * @param seed The seed.
     * @param count The number of days.
     * @return The weather.
     */
    private List<Weather> list(long seed, int count)
    {
        final WeatherSource source = new WeatherSource(climate, seed, new GameDate(SEPTEMBER));
        final List<Weather> days = new ArrayList<>();
        for (int i = 0; i < count; i++)
        {
            days.add(source.get(0));
            source.advance();
        }
        return days;
    }

    /**
     * Test that a seed always gives the same days, and that the forecast comes true.
     */
    @Test
    void testSame()
    {
        final List<Weather> days = list(5, WINTER);
        assertEquals(days, list(5, WINTER));
        assertNotEquals(days, list(6, WINTER));

        final WeatherSource source = new WeatherSource(climate, 5, new GameDate(SEPTEMBER));
        for (int i = 0; i <= WeatherSource.FORECAST; i++)
        {
            assertEquals(days.get(i), source.get(i));
        }
    }

    /**
     * Test that every winter has bad weather and dry spells, that most have storms, and that the snow comes sooner and
     * deeper high up.
     */
    @Test
    void testWinters()
    {
        int storms = 0;
        int spells = 0;
        for (int seed = 0; seed < COUNT; seed++)
        {
            final List<Weather> days = list(seed, AUTUMN + WINTER);
            final Snowpack snowpack = new Snowpack(1000, 3000);
            int low = 0;
            int high = 0;
            int dry = 0;
            int longest = 0;
            boolean storm = false;
            for (int i = 0; i < days.size(); i++)
            {
                final Weather weather = days.get(i);
                snowpack.update(weather);
                if (i >= AUTUMN)
                {
                    low += snowpack.getDepth(1300, Exposure.NORTH) >= 20 ? 1 : 0;
                    high += snowpack.getDepth(2400, Exposure.NORTH) >= 20 ? 1 : 0;
                    dry = weather.sky().isWet() ? 0 : dry + 1;
                    longest = Math.max(longest, dry);
                    storm |= weather.sky() == Sky.STORM;
                }
            }
            final String winter = "Winter " + seed + ": " + low + " days low, " + high + " days high";
            assertTrue(high >= low, winter);
            assertTrue(high > WINTER / 2, winter);
            storms += storm ? 1 : 0;
            spells += longest >= 10 ? 1 : 0;
        }
        assertTrue(storms > COUNT * 0.8, storms + " winters with storms");
        assertTrue(spells > COUNT / 2, spells + " winters with a dry spell");
    }
}
