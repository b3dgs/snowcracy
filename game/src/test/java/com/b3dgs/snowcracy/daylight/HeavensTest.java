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
 * Test {@link Heavens}.
 */
final class HeavensTest
{
    /** The shortest day of the year. */
    private static final double WINTER = 354;
    /** The longest day of the year. */
    private static final double SUMMER = 171;
    /** The first day of the spring. */
    private static final double SPRING = 78;
    /** Noon, in days. */
    private static final double NOON = 0.5;
    /** Six in the morning, in days. */
    private static final double MORNING = 0.25;
    /** Six in the evening, in days. */
    private static final double EVENING = 0.75;

    /** The heavens. */
    private final Heavens heavens = new Heavens();

    /**
     * Create the test.
     */
    HeavensTest()
    {
        super();
    }

    /**
     * Get the sun.
     * 
     * @param time The time, in days.
     * @param exposure The direction the main face looks at.
     * @return The sun.
     */
    private Body getSun(double time, Exposure exposure)
    {
        heavens.set(time, exposure);
        return heavens.getSun();
    }

    /**
     * Test that the sun rises in the east and sets in the west, whatever the viewer looks at.
     */
    @Test
    void testEastWest()
    {
        // A face that looks at the south is seen by a viewer who looks at the north.
        assertEquals(1, getSun(SPRING + MORNING, Exposure.SOUTH).getX(), 0.01, "East on the right");
        assertEquals(-1, getSun(SPRING + EVENING, Exposure.SOUTH).getX(), 0.01, "West on the left");
        assertEquals(-1, getSun(SPRING + MORNING, Exposure.NORTH).getX(), 0.01, "East on the left");
        assertEquals(1, getSun(SPRING + EVENING, Exposure.NORTH).getX(), 0.01, "West on the right");
        assertEquals(-1, getSun(SPRING + MORNING, Exposure.EAST).getY(), 0.01, "East behind the viewer");
        assertEquals(1, getSun(SPRING + EVENING, Exposure.EAST).getY(), 0.01, "West ahead");
        assertEquals(1, getSun(SPRING + MORNING, Exposure.WEST).getY(), 0.01, "East ahead");
        assertEquals(0, heavens.getSun().getHeight(), 1, "Night and day are as long");
    }

    /**
     * Test that the sun is in the south at noon, higher in summer.
     */
    @Test
    void testNoon()
    {
        assertEquals(21, getSun(WINTER + NOON, Exposure.EAST).getHeight(), 0.2);
        assertEquals(-90, heavens.getSun().getSide(), 0.5, "South on the left");
        assertEquals(68, getSun(SUMMER + NOON, Exposure.WEST).getHeight(), 0.2);
        assertEquals(90, heavens.getSun().getSide(), 0.5, "South on the right");
        assertEquals(-68, getSun(WINTER, Exposure.EAST).getHeight(), 0.2, "Midnight");
        assertTrue(getSun(WINTER + 0.7, Exposure.EAST).getHeight() < 0, "It is dark at five in winter");
        assertTrue(getSun(SUMMER + 0.7, Exposure.EAST).getHeight() > 20, "Not in summer");
    }

    /**
     * Test that a full moon is up in the night, on the other side of the sun, and a new one beside it.
     */
    @Test
    void testMoon()
    {
        double full = 0;
        double fresh = 0;
        double most = 0;
        double least = 1;
        for (int day = 0; day < 30; day++)
        {
            heavens.set(day, Exposure.EAST);
            if (heavens.getMoonlight() > most)
            {
                most = heavens.getMoonlight();
                full = day;
            }
            if (heavens.getMoonlight() < least)
            {
                least = heavens.getMoonlight();
                fresh = day;
            }
        }
        assertEquals(1, most, 0.02);
        assertEquals(0, least, 0.02);
        assertEquals(14.8, Math.abs(full - fresh), 1);
        heavens.set(full, Exposure.EAST);
        assertTrue(heavens.getMoon().getHeight() > 50, "High in a winter midnight");
        heavens.set(fresh + NOON, Exposure.EAST);
        assertEquals(heavens.getSun().getX(), heavens.getMoon().getX(), 0.15);
        assertEquals(heavens.getSun().getZ(), heavens.getMoon().getZ(), 0.15);
    }
}
