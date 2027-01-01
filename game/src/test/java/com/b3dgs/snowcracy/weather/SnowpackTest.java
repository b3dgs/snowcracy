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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.terrain.SnowDepths;

/**
 * Test {@link Snowpack} and {@link Weather}.
 */
final class SnowpackTest
{
    /** The lowest ground. */
    private static final double BASE = 1000;
    /** The accuracy. */
    private static final double ACCURACY = 0.001;
    /** The highest ground. */
    private static final double TOP = 3000;
    /** A middle altitude. */
    private static final double MIDDLE = 2000;

    /** The snow. */
    private final Snowpack snowpack = new Snowpack(BASE, TOP);

    /**
     * Create the test.
     */
    SnowpackTest()
    {
        super();
    }

    /**
     * Get the snow on the trees.
     * 
     * @param altitude The altitude, in meters.
     * @return The snow, from 0 to 1.
     */
    private double getTrees(double altitude)
    {
        final SnowDepths seen = snowpack.getDepths();
        return seen.getTrees((int) seen.getPlace(altitude));
    }

    /**
     * Get the snow most of the time of a cloudy day of January.
     * 
     * @param altitude The altitude, in meters.
     * @param exposure The exposure.
     * @param middle The temperature at the middle altitude.
     * @return The quality.
     */
    private SnowQuality getQuality(double altitude, Exposure exposure, double middle)
    {
        final Weather weather = new Weather(Sky.CLOUDY, middle + 12, 6, 0, 0.3, 20);
        return new SnowDay(snowpack, weather, new GameDate(15), 17).getMain(altitude, exposure);
    }

    /**
     * Let days pass.
     * 
     * @param sky What the sky does.
     * @param middle The temperature at the middle altitude.
     * @param water What falls, in millimeters.
     * @param days The number of days.
     */
    private void pass(Sky sky, double middle, double water, int days)
    {
        for (int i = 0; i < days; i++)
        {
            snowpack.update(new Weather(sky, middle + 12, 6, water, 0.3, 20));
        }
    }

    /**
     * Test that there is no snow at first, and that the ground is bare everywhere.
     */
    @Test
    void testEmpty()
    {
        assertEquals(0, snowpack.getDepth(TOP, Exposure.NORTH));
        assertEquals(SnowQuality.NONE, getQuality(TOP, Exposure.NORTH, -8));
        assertEquals(0, getTrees(TOP));
    }

    /**
     * Test that it snows up there while it rains down there.
     */
    @Test
    void testFall()
    {
        pass(Sky.WET, -1, 20, 3);
        assertEquals(0, snowpack.getDepth(BASE, Exposure.NORTH));
        assertTrue(snowpack.getDepth(TOP, Exposure.NORTH) > snowpack.getDepth(MIDDLE, Exposure.NORTH));
        assertEquals(SnowQuality.POWDER, getQuality(TOP, Exposure.NORTH, -8));

        final Weather weather = new Weather(Sky.WET, 12, 6, 20, 0.3, 20);
        assertTrue(weather.isSnow(TOP));
        assertFalse(weather.isSnow(BASE));
        assertFalse(new Weather(Sky.CLEAR, 12, 6, 0, 0.3, 20).isSnow(TOP));
    }

    /**
     * Test the snow on the trees: it comes with a snowfall, most of it falls in the next days, some stays in the cold,
     * and the wind or a warm day takes it all.
     */
    @Test
    void testTrees()
    {
        pass(Sky.WET, -8, 20, 2);
        assertEquals(1, getTrees(MIDDLE));
        pass(Sky.CLOUDY, -8, 0, 1);
        final double next = getTrees(MIDDLE);
        assertTrue(next > 0.5 && next < 1, () -> "Next day " + next);
        pass(Sky.CLOUDY, -8, 0, 10);
        final double rest = getTrees(MIDDLE);
        assertTrue(rest > 0.2 && rest < 0.3, () -> "Later " + rest);
        snowpack.update(new Weather(Sky.CLOUDY, 4, 6, 0, 0.3, 100));
        assertEquals(0, getTrees(MIDDLE));
        pass(Sky.WET, -8, 20, 2);
        final double deep = snowpack.getDepth(MIDDLE, Exposure.NORTH);
        pass(Sky.CLEAR, 3, 0, 1);
        assertEquals(0, getTrees(MIDDLE));
        assertTrue(snowpack.getDepth(MIDDLE, Exposure.NORTH) > deep / 2);
    }

    /**
     * Test that the snow settles in the cold, then thaws in the sun, on the south first, and freezes again.
     */
    @Test
    void testQuality()
    {
        pass(Sky.WET, -8, 25, 4);
        final double fresh = snowpack.getDepth(MIDDLE, Exposure.SOUTH);
        pass(Sky.CLOUDY, -8, 0, 5);
        assertTrue(snowpack.getDepth(MIDDLE, Exposure.SOUTH) < fresh);
        assertEquals(SnowQuality.PACKED, getQuality(MIDDLE, Exposure.SOUTH, -8));

        pass(Sky.CLEAR, 1, 0, 2);
        assertEquals(SnowQuality.WET, getQuality(MIDDLE, Exposure.SOUTH, 4));
        assertTrue(snowpack.getDepth(MIDDLE, Exposure.SOUTH) < snowpack.getDepth(MIDDLE, Exposure.NORTH));
        final SnowDepths seen = snowpack.getDepths();
        final int middle = (int) seen.getPlace(MIDDLE);
        assertEquals(snowpack.getDepth(MIDDLE, Exposure.SOUTH), seen.getDepth(middle, -1, 0), ACCURACY);
        assertEquals(snowpack.getDepth(MIDDLE, Exposure.NORTH), seen.getDepth(middle, 1, 0), ACCURACY);
        pass(Sky.CLEAR, -9, 0, 1);
        final Weather cold = new Weather(Sky.CLOUDY, 3, 6, 0, 0.3, 20);
        assertEquals(SnowQuality.ICY,
                     new SnowDay(snowpack, cold, new GameDate(15), 17).getQuality(MIDDLE, Exposure.SOUTH, 9));

        pass(Sky.CLEAR, 14, 0, 40);
        assertEquals(0, snowpack.getDepth(MIDDLE, Exposure.NORTH));
    }

    /**
     * Test the altitude from which the ground is white: none before the snow, then over the rain.
     */
    @Test
    void testLine()
    {
        final Snowpack snowpack = new Snowpack(1000, 3000);
        assertEquals(Double.POSITIVE_INFINITY, snowpack.getLine(Exposure.NORTH));
        snowpack.update(new Weather(Sky.WET, 12, 6, 30, 0.35, 20));
        final double line = snowpack.getLine(Exposure.NORTH);
        assertTrue(line > 1000 && line < 3000, () -> "White from " + line + " m");
        assertTrue(snowpack.getDepth(line, Exposure.NORTH) >= 5);
        assertTrue(snowpack.getDepth(line - 50, Exposure.NORTH) < 5);
    }
}
