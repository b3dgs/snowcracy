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
package com.b3dgs.snowcracy.atmosphere;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.weather.Sky;
import com.b3dgs.snowcracy.weather.Weather;

/**
 * Test {@link Air}.
 */
final class AirTest
{
    /** The air. */
    private final Air air = new Air();

    /**
     * Create the test.
     */
    AirTest()
    {
        super();
    }

    /**
     * Test that fog fills the valley on cold days without wind only.
     */
    @Test
    void testValley()
    {
        air.setWeather(Days.create(Sky.CLEAR, 5, 0, Weather.CALM - 1));
        assertTrue(air.get(AirValue.VALLEY) > 0.5);
        assertEquals(0, air.get(AirValue.CLOUDS));

        air.clear();
        air.setWeather(Days.create(Sky.CLEAR, 5, 0, Weather.CALM));
        assertEquals(0, air.get(AirValue.VALLEY), "The wind takes it away");

        air.clear();
        air.setWeather(Days.create(Sky.CLEAR, Weather.MILD, 0, Weather.CALM - 1));
        assertEquals(0, air.get(AirValue.VALLEY), "It is too warm");

        air.clear();
        air.setWeather(Days.create(Sky.WET, 5, 10, Weather.CALM - 1));
        assertEquals(0, air.get(AirValue.VALLEY), "The clouds are on the summits");
        assertTrue(air.get(AirValue.SUMMITS) > 0.5);
    }

    /**
     * Test that a storm is darker and lower than a snowfall, and that the snow falls as much as the weather says.
     */
    @Test
    void testStorm()
    {
        air.setWeather(Days.create(Sky.WET, 5, 8, 30));
        final double fall = air.get(AirValue.FALL);
        final double bottom = air.get(AirValue.SUMMITS_BOTTOM);
        final double darkness = air.get(AirValue.DARKNESS);
        assertTrue(fall > 0);

        air.clear();
        air.setWeather(Days.create(Sky.STORM, 5, 20, 80));
        assertTrue(air.get(AirValue.FALL) > fall);
        assertTrue(air.get(AirValue.SUMMITS_BOTTOM) < bottom);
        assertTrue(air.get(AirValue.DARKNESS) > darkness);
        assertEquals(80, air.get(AirValue.GUSTS));
    }

    /**
     * Test that the first weather is seen at once, and the next ones little by little.
     */
    @Test
    void testUpdate()
    {
        air.setWeather(Days.create(Sky.CLEAR, 5, 0, 20));
        air.setWeather(Days.create(Sky.STORM, 5, 20, 80));
        assertEquals(0, air.get(AirValue.CLOUDS));
        air.update(0.1);
        final double clouds = air.get(AirValue.CLOUDS);
        assertTrue(clouds > 0 && clouds < 0.3, () -> "Clouds " + clouds);
        for (int i = 0; i < 100; i++)
        {
            air.update(0.1);
        }
        assertEquals(1, air.get(AirValue.CLOUDS), 0.001);
    }

    /**
     * Test that it snows up there and rains down there.
     */
    @Test
    void testSnowShare()
    {
        air.setWeather(Days.create(Sky.WET, 10, 10, 20));
        assertEquals(0, air.getSnowShare(1000));
        assertEquals(1, air.getSnowShare(2000));
        assertEquals(0.5, air.getSnowShare(1500), 0.001);
    }

    /**
     * Test that a weather is shown for a while when the days pass too fast to be seen.
     */
    @Test
    void testFastDays()
    {
        final Weather fine = Days.create(Sky.CLEAR, 5, 0, 20);
        final Weather storm = Days.create(Sky.STORM, 5, 20, 80);
        air.setWeather(fine);
        air.setWeather(storm);
        for (int i = 0; i < 10; i++)
        {
            air.update(0.1);
            air.setWeather(i % 2 == 0 ? fine : storm);
        }
        assertTrue(air.get(AirValue.CLOUDS) > 0.7, "The storm is still shown");
        for (int i = 0; i < 20; i++)
        {
            air.update(0.1);
            air.setWeather(fine);
        }
        assertTrue(air.get(AirValue.CLOUDS) < 0.5, "Its time is over");
    }

    /**
     * Test that the wind is seen up there before it is in the valley.
     */
    @Test
    void testWind()
    {
        air.setWeather(Days.create(Sky.CLEAR, 5, 0, 30));
        assertTrue(air.getWind(1000) < 0);
        assertEquals(0, air.getWind(1500), 0.001);
        assertTrue(air.getWind(2500) > 0);
        air.clear();
        air.setWeather(Days.create(Sky.STORM, 5, 0, 90));
        assertEquals(1, air.getWind(1500), 0.001);
    }
}
