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

import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.terrain.SnowLines;

/**
 * Test {@link Snowpack} and {@link Weather}.
 */
final class SnowpackTest
{
    /** The lowest ground. */
    private static final double BASE = 1000;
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
        assertEquals(SnowQuality.NONE, snowpack.getQuality(TOP, Exposure.NORTH));
        assertTrue(snowpack.getLines().north() > TOP);
    }

    /**
     * Test that it snows up there while it rains down there, and that the white ground starts between them.
     */
    @Test
    void testFall()
    {
        pass(Sky.WET, -1, 20, 3);
        assertEquals(0, snowpack.getDepth(BASE, Exposure.NORTH));
        assertTrue(snowpack.getDepth(TOP, Exposure.NORTH) > snowpack.getDepth(MIDDLE, Exposure.NORTH));
        assertEquals(SnowQuality.POWDER, snowpack.getQuality(TOP, Exposure.NORTH));
        final SnowLines lines = snowpack.getLines();
        assertTrue(lines.north() > BASE && lines.north() < MIDDLE, () -> lines.toString());

        final Weather weather = new Weather(Sky.WET, 12, 6, 20, 0.3, 20);
        assertTrue(weather.isSnow(TOP));
        assertFalse(weather.isSnow(BASE));
        assertFalse(new Weather(Sky.CLEAR, 12, 6, 0, 0.3, 20).isSnow(TOP));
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
        assertEquals(SnowQuality.PACKED, snowpack.getQuality(MIDDLE, Exposure.SOUTH));

        pass(Sky.CLEAR, 1, 0, 2);
        assertEquals(SnowQuality.WET, snowpack.getQuality(MIDDLE, Exposure.SOUTH));
        assertTrue(snowpack.getDepth(MIDDLE, Exposure.SOUTH) < snowpack.getDepth(MIDDLE, Exposure.NORTH));
        assertTrue(snowpack.getLines().south() > snowpack.getLines().north());
        pass(Sky.CLEAR, -9, 0, 1);
        assertEquals(SnowQuality.ICY, snowpack.getQuality(MIDDLE, Exposure.SOUTH));

        pass(Sky.CLEAR, 14, 0, 40);
        assertEquals(0, snowpack.getDepth(MIDDLE, Exposure.NORTH));
    }
}
