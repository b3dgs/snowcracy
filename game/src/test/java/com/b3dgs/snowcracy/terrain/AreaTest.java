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
package com.b3dgs.snowcracy.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * Test {@link Area} with its {@link MapSettings}.
 */
final class AreaTest
{
    /**
     * Create the test.
     */
    AreaTest()
    {
        super();
    }

    /**
     * Test that a mountain made by hand has the same ground with any number, and a random one another ground.
     * 
     * @param area The mountain.
     */
    @ParameterizedTest
    @EnumSource
    void testSeed(Area area)
    {
        final MapSettings first = area.createSettings(3);
        final MapSettings second = area.createSettings(4);
        assertEquals(area, first.area());
        assertEquals(3, first.seed());
        assertNotEquals(first, second);
        assertEquals(area != Area.RANDOM, first.getGroundSeed() == second.getGroundSeed());
        assertThrows(IllegalArgumentException.class, () -> new MapSettings(1, 2500, 80, 0.5, 0.5, 0.5, Exposure.EAST, null));
    }

    /**
     * Test that a saved game gives the same mountain, and that the file of a random one does not change.
     * 
     * @param area The mountain.
     */
    @ParameterizedTest
    @EnumSource
    void testSave(Area area)
    {
        final MapSettings settings = area.createSettings(5);
        final StateWriter file = new StateWriter();
        settings.write(file);
        final byte[] data = file.end();
        assertEquals(area != Area.RANDOM, new String(data, StandardCharsets.UTF_8).contains("\"area\""));
        assertEquals(settings, MapSettings.read(new StateReader(new JsonReader().read(data, "test").asObject())));
    }

    /**
     * Test that the drawing of a mountain is on its area, with one highest summit.
     * 
     * @param area The mountain.
     */
    @ParameterizedTest
    @EnumSource(mode = EnumSource.Mode.EXCLUDE, names = "RANDOM")
    void testRelief(Area area)
    {
        final Relief relief = area.getRelief();
        assertTrue(relief.rise() < area.createSettings(1).maxHeight());
        final double highest = Math.max(relief.summits().stream().mapToDouble(Massif.Summit::height).max().orElse(0),
                                        relief.cones().stream().mapToDouble(Cone::height).max().orElse(0));
        assertEquals(1, highest);
        assertFalse(relief.village().u() < 0.2 || relief.village().u() > 0.8);
    }
}
