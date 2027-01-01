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
package com.b3dgs.snowcracy.avalanche;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.terrain.Terrain;
import com.b3dgs.snowcracy.weather.Sky;
import com.b3dgs.snowcracy.weather.Snowpack;
import com.b3dgs.snowcracy.weather.Weather;

/**
 * Test {@link Avalanches}, {@link AvalancheRules} and {@link DangerLevel}.
 */
final class AvalanchesTest
{
    /** The most bytes of the file. */
    private static final int LIMIT = 10_000;
    /** A cold day without wind nor snow, with the sea level at 4 degrees. */
    private static final Weather CALM = new Weather(Sky.CLOUDY, 4, 6, 0, 0.3, 10);
    /** A lot of snow without wind. */
    private static final Weather SNOW = new Weather(Sky.WET, 4, 6, 20, 0.3, 10);
    /** The same snow in a storm. */
    private static final Weather STORM = new Weather(Sky.STORM, 4, 6, 20, 0.3, 90);
    /** A warm day in the sun. */
    private static final Weather THAW = new Weather(Sky.CLEAR, 18, 6, 0, 0.3, 10);

    /** The file of the rules. */
    private final String file = new String(Game.createResources()
                                               .readBytes(new ResourceKey("season/avalanche.json"), LIMIT),
                                           StandardCharsets.UTF_8);
    /** The rules. */
    private final AvalancheRules rules = AvalancheRules.read(parse(file));
    /** The ground. */
    private final Terrain terrain = TestArea.TERRAIN;
    /** The snow. */
    private final Snowpack snowpack = new Snowpack(terrain.getBase(), terrain.getSettings().maxHeight());
    /** The danger. */
    private final Avalanches avalanches = new Avalanches(rules, terrain);

    /**
     * Create the test.
     */
    AvalanchesTest()
    {
        super();
    }

    /**
     * Read a text.
     * 
     * @param text The text.
     * @return What it holds.
     */
    private static JsonValue parse(String text)
    {
        return new JsonReader().read(text.getBytes(StandardCharsets.UTF_8), "test");
    }

    /**
     * Let days pass.
     * 
     * @param weather Their weather.
     * @param days How many they are.
     */
    private void pass(Weather weather, int days)
    {
        for (int i = 0; i < days; i++)
        {
            snowpack.update(weather);
            avalanches.update(weather);
        }
    }

    /**
     * Get a calm mountain with a deep and settled snow.
     */
    private void settle()
    {
        pass(SNOW, 10);
        pass(CALM, 20);
    }

    /**
     * Get the number of the level of a day.
     * 
     * @param weather Its weather.
     * @return The number.
     */
    private int getNumber(Weather weather)
    {
        return avalanches.getLevel(weather, snowpack).getNumber();
    }

    /**
     * Test that nothing slides without snow on the ground, nor on a settled one.
     */
    @Test
    void testLow()
    {
        assertEquals(DangerLevel.LOW, avalanches.getLevel(THAW, snowpack));
        settle();
        assertEquals(DangerLevel.LOW, avalanches.getLevel(CALM, snowpack));
    }

    /**
     * Test that the snow raises the danger the day it falls, more in the wind, and that it goes down in the next days.
     */
    @Test
    void testSnow()
    {
        settle();
        final int snow = getNumber(SNOW);
        assertTrue(snow >= 2, "Level " + snow);
        assertTrue(getNumber(STORM) > snow);

        pass(STORM, 3);
        int last = getNumber(STORM);
        assertEquals(DangerLevel.VERY_HIGH.getNumber(), last);
        for (int i = 0; i < 12; i++)
        {
            final int next = getNumber(CALM);
            assertTrue(next <= last);
            last = next;
            pass(CALM, 1);
        }
        assertEquals(1, last);
    }

    /**
     * Test that the thaw raises the danger on a settled snow.
     */
    @Test
    void testThaw()
    {
        settle();
        assertTrue(getNumber(THAW) > getNumber(CALM));
    }

    /**
     * Test that the same snow is more dangerous on a steeper mountain.
     */
    @Test
    void testSlope()
    {
        final String calm = file.replaceFirst("\"steep\": [0-9.]+", "\"steep\": 1000.0");
        final Avalanches flat = new Avalanches(AvalancheRules.read(parse(calm)), terrain);
        pass(SNOW, 4);
        for (int i = 0; i < 4; i++)
        {
            flat.update(SNOW);
        }
        assertTrue(flat.getLevel(SNOW, snowpack).getNumber() < getNumber(SNOW));
    }

    /**
     * Test that a saved danger is found again, and that an older game takes it from its fresh snow.
     */
    @Test
    void testSave()
    {
        settle();
        pass(SNOW, 3);
        final StateWriter writer = new StateWriter();
        avalanches.write(writer);
        final Avalanches other = new Avalanches(rules, terrain);
        other.read(new StateReader(new JsonReader().read(writer.end(), "test").asObject()), snowpack);
        assertEquals(avalanches.getLevel(CALM, snowpack), other.getLevel(CALM, snowpack));

        other.read(new StateReader(parse("{}").asObject()), snowpack);
        assertTrue(other.getLevel(CALM, snowpack).isAtLeast(DangerLevel.MODERATE));
    }

    /**
     * Test that the values of the file are checked.
     */
    @Test
    void testRules()
    {
        final JsonValue wind = parse(file.replaceFirst("\"gale\": [0-9.]+", "\"gale\": 1.0"));
        assertThrows(DefinitionException.class, () -> AvalancheRules.read(wind));
        for (final String level : new String[]
        {
            "moderate", "considerable", "high"
        })
        {
            final JsonValue order = parse(file.replaceFirst('"' + level + "\": [0-9.]+", '"' + level + "\": 999.0"));
            assertThrows(DefinitionException.class, () -> AvalancheRules.read(order), level);
        }
    }
}
