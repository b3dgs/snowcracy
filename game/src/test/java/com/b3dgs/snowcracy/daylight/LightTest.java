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
package com.b3dgs.snowcracy.daylight;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.terrain.Exposure;

/**
 * Test {@link Light}.
 */
final class LightTest
{
    /** A day of the spring. */
    private static final int DAY = 100;

    /** The light. */
    private final Light light = new Light();
    /** The sun and the moon. */
    private final Heavens heavens = new Heavens();

    /**
     * Create the test.
     */
    LightTest()
    {
        super();
    }

    /**
     * Find the hour of the evening when the sun is at a height.
     * 
     * @param height The height, in degrees.
     */
    private void lower(double height)
    {
        double time = DAY + 0.5;
        heavens.set(time, Exposure.EAST);
        while (heavens.getSun().getHeight() > height)
        {
            time += 0.001;
            heavens.set(time, Exposure.EAST);
        }
    }

    /**
     * Test that the map keeps its colors in the middle of the day.
     */
    @Test
    void testNoon()
    {
        assertEquals(0xFFFFFFFF, light.getTint());
        heavens.set(DAY + 0.5, Exposure.EAST);
        light.set(heavens, 0, 1);
        for (int i = 0; i < Light.COLORS; i++)
        {
            assertEquals(1, light.getLit(i));
            assertTrue(light.getShade(i) > 0.85);
        }
        assertTrue(light.getReach() < 0, "All is lit");
        assertEquals(0xFFFFFFFF, light.getTint());
    }

    /**
     * Test that the evening is warm, last on the summits, and that the night is blue.
     */
    @Test
    void testEvening()
    {
        lower(2);
        light.set(heavens, 0, 1);
        assertTrue(light.getLit(0) > light.getLit(2) + 0.3, "Warm in the light");
        assertTrue(light.getShade(0) < light.getShade(2), "Cold out of it");
        assertTrue(light.getReach() > 0.3 && light.getReach() < 0.9);
        final double contrast = light.getLit(0) - light.getShade(0);
        light.set(heavens, 1, 1);
        assertTrue(light.getLit(0) - light.getShade(0) < contrast / 2, "Soft under the clouds");

        lower(-20);
        light.set(heavens, 0, 1);
        assertTrue(light.getLit(2) > light.getLit(0) * 1.3);
        assertTrue(light.getLit(0) > 0.2 && light.getLit(0) < 0.7, "Still seen");
        assertEquals(heavens.getMoon(), light.getSource());
    }

    /**
     * Test that the light never jumps, moon included.
     */
    @Test
    void testSmooth()
    {
        final double step = 0.0005;
        heavens.set(DAY, Exposure.EAST);
        light.set(heavens, 0, 1);
        for (double time = DAY; time < DAY + 30; time += step)
        {
            final double lit = light.getLit(0);
            final double shade = light.getShade(0);
            heavens.set(time, Exposure.EAST);
            light.set(heavens, 0, 1);
            assertEquals(lit, light.getLit(0), 0.03);
            assertEquals(shade, light.getShade(0), 0.03);
        }
    }

    /**
     * Test that less of the night is shown when it is asked.
     */
    @Test
    void testDepth()
    {
        lower(-20);
        light.set(heavens, 0, 1);
        final double night = light.getLit(1);
        light.set(heavens, 0, 0.35);
        assertEquals(1 - (1 - night) * 0.35, light.getLit(1), 0.001);
        light.set(heavens, 0, 0);
        assertEquals(1, light.getLit(1));
    }
}
