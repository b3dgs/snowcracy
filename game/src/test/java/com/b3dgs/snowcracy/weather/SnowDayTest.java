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

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.terrain.Exposure;

/**
 * Test {@link SnowDay} and {@link Sunshine}.
 */
final class SnowDayTest
{
    /** The altitude of the snow. */
    private static final double ALTITUDE = 2000;
    /** The hour the lifts close. */
    private static final int CLOSING = 17;
    /** A day of January. */
    private static final GameDate JANUARY = new GameDate(15);
    /** A day of March. */
    private static final GameDate MARCH = new GameDate(80);
    /** An hour that never comes in a day. */
    private static final int NEVER = 99;

    /** The snow: deep and settled. */
    private final Snowpack snowpack = new Snowpack(1000, 3000);

    /**
     * Create the test.
     */
    SnowDayTest()
    {
        super();
        pass(Sky.WET, -8, 25, 10);
        pass(Sky.CLOUDY, -8, 0, 6);
    }

    /**
     * Get a weather.
     * 
     * @param sky What the sky does.
     * @param mean The temperature at the altitude of the snow.
     * @param water What falls, in millimeters.
     * @return The weather.
     */
    private static Weather getWeather(Sky sky, double mean, double water)
    {
        return new Weather(sky, mean + 12, 6, water, 0.3, 20);
    }

    /**
     * Let days pass.
     * 
     * @param sky What the sky does.
     * @param mean The temperature at the altitude of the snow.
     * @param water What falls, in millimeters.
     * @param days The number of days.
     */
    private void pass(Sky sky, double mean, double water, int days)
    {
        for (int i = 0; i < days; i++)
        {
            snowpack.update(getWeather(sky, mean, water));
        }
    }

    /**
     * Create a dry day.
     * 
     * @param sky What the sky does.
     * @param mean The temperature at the altitude of the snow.
     * @param date The date.
     * @return The day.
     */
    private SnowDay create(Sky sky, double mean, GameDate date)
    {
        return new SnowDay(snowpack, getWeather(sky, mean, 0), date, CLOSING);
    }

    /**
     * Get the first hour a side has a snow.
     * 
     * @param day The day.
     * @param exposure The side.
     * @param quality The snow.
     * @return The hour, {@link #NEVER} if it has not while the lifts run.
     */
    private static int find(SnowDay day, Exposure exposure, SnowQuality quality)
    {
        for (int hour = SnowDay.FIRST; hour < CLOSING; hour++)
        {
            if (day.getQuality(ALTITUDE, exposure, hour) == quality)
            {
                return hour;
            }
        }
        return NEVER;
    }

    /**
     * Test a fine day of January: the south is soft from one in the afternoon then wet, the north is hard in the
     * morning and stays good after.
     */
    @Test
    void testSouthAndNorth()
    {
        final SnowDay day = create(Sky.CLEAR, -4, JANUARY);
        assertEquals(13, find(day, Exposure.SOUTH, SnowQuality.SOFT));
        assertEquals(15, find(day, Exposure.SOUTH, SnowQuality.WET));

        assertEquals(SnowQuality.HARD, day.getQuality(ALTITUDE, Exposure.NORTH, 9));
        assertEquals(SnowQuality.HARD, day.getQuality(ALTITUDE, Exposure.NORTH, 11));
        for (int hour = 12; hour < CLOSING; hour++)
        {
            assertEquals(SnowQuality.PACKED, day.getQuality(ALTITUDE, Exposure.NORTH, hour));
        }
        assertEquals(SnowQuality.PACKED, day.getMain(ALTITUDE, Exposure.NORTH));
        assertEquals(CLOSING, day.getClosing());
    }

    /**
     * Test that the east is loosened first in the morning, and that the west is still fine when the east is soft.
     */
    @Test
    void testEastAndWest()
    {
        final SnowDay cold = create(Sky.CLEAR, -4, JANUARY);
        assertTrue(find(cold, Exposure.EAST, SnowQuality.PACKED) < find(cold, Exposure.WEST, SnowQuality.PACKED));
        final SnowDay mild = create(Sky.CLEAR, 0, JANUARY);
        assertTrue(find(mild, Exposure.EAST, SnowQuality.SOFT) < find(mild, Exposure.WEST, SnowQuality.SOFT));
    }

    /**
     * Test that a snow that thawed the day before is icy in the morning, longer on the north, unless fresh snow covers
     * it.
     */
    @Test
    void testIce()
    {
        pass(Sky.CLEAR, 4, 0, 1);
        final SnowDay day = create(Sky.CLEAR, -4, JANUARY);
        for (final Exposure exposure : Exposure.values())
        {
            assertEquals(SnowQuality.ICY, day.getQuality(ALTITUDE, exposure, 9));
        }
        assertEquals(SnowQuality.ICY, day.getQuality(ALTITUDE, Exposure.NORTH, 12));
        assertNotEquals(SnowQuality.ICY, day.getQuality(ALTITUDE, Exposure.SOUTH, 12));
        assertEquals(SnowQuality.PACKED, day.getQuality(ALTITUDE, Exposure.NORTH, 16));

        pass(Sky.WET, -8, 25, 1);
        assertEquals(NEVER, find(create(Sky.CLEAR, -4, JANUARY), Exposure.NORTH, SnowQuality.ICY));
    }

    /**
     * Test that clouds keep the south good, and that the higher sun of March thaws it earlier, and the north too.
     */
    @Test
    void testCloudsAndSeason()
    {
        assertEquals(NEVER, find(create(Sky.CLOUDY, -4, JANUARY), Exposure.SOUTH, SnowQuality.SOFT));
        final SnowDay january = create(Sky.CLEAR, 0, JANUARY);
        final SnowDay march = create(Sky.CLEAR, 0, MARCH);
        assertTrue(find(march, Exposure.SOUTH, SnowQuality.SOFT) < find(january, Exposure.SOUTH, SnowQuality.SOFT));
        assertEquals(NEVER, find(january, Exposure.NORTH, SnowQuality.SOFT));
        assertTrue(find(march, Exposure.NORTH, SnowQuality.SOFT) < CLOSING);
    }

    /**
     * Test that what thawed freezes again in the evening, and stays wet in a night without frost.
     */
    @Test
    void testNight()
    {
        final SnowDay cold = create(Sky.CLEAR, -4, JANUARY);
        assertEquals(SnowQuality.WET, cold.getQuality(ALTITUDE, Exposure.SOUTH, 16));
        assertEquals(SnowQuality.ICY, cold.getQuality(ALTITUDE, Exposure.SOUTH, 24));
        pass(Sky.CLOUDY, 5, 0, 1);
        assertEquals(SnowQuality.WET, create(Sky.CLOUDY, 5, MARCH).getQuality(ALTITUDE, Exposure.NORTH, 9));
    }

    /**
     * Test that rain makes the snow wet, that fresh snow is powder on every side, and that a run without natural snow
     * has the one of the cannons.
     */
    @Test
    void testFall()
    {
        final Weather rain = getWeather(Sky.WET, 2, 40);
        assertEquals(rain, new SnowDay(snowpack, rain, JANUARY, CLOSING).getWeather());
        assertEquals(SnowQuality.WET, new SnowDay(snowpack, rain, JANUARY, CLOSING).getMain(ALTITUDE, Exposure.NORTH));

        pass(Sky.WET, -8, 25, 1);
        final SnowDay fresh = create(Sky.CLOUDY, -8, JANUARY);
        for (final Exposure exposure : Exposure.values())
        {
            assertEquals(SnowQuality.POWDER, fresh.getMain(ALTITUDE, exposure));
        }

        final SnowDay bare = new SnowDay(new Snowpack(1000, 3000), getWeather(Sky.CLEAR, -4, 0), JANUARY, CLOSING);
        assertEquals(SnowQuality.NONE, bare.getMain(ALTITUDE, Exposure.SOUTH));
        assertEquals(SnowQuality.SOFT, bare.getRunQuality(ALTITUDE, Exposure.SOUTH, 13));
    }

    /**
     * Test the sun: in the east in the morning, in the west in the afternoon, higher in the spring, under the horizon
     * at night.
     */
    @Test
    void testSunshine()
    {
        assertTrue(Sunshine.getLight(JANUARY, 9, Exposure.EAST) > Sunshine.getLight(JANUARY, 9, Exposure.WEST));
        assertTrue(Sunshine.getLight(JANUARY, 15, Exposure.WEST) > Sunshine.getLight(JANUARY, 15, Exposure.EAST));
        assertTrue(Sunshine.getLight(JANUARY, 12, Exposure.SOUTH) > 0.5);
        assertTrue(Sunshine.getLight(JANUARY, 12, Exposure.NORTH) < 0.1);
        assertTrue(Sunshine.getLight(MARCH, 12, Exposure.NORTH) > 0.3);
        assertEquals(0, Sunshine.getLight(MARCH, 22, Exposure.SOUTH));
    }
}
