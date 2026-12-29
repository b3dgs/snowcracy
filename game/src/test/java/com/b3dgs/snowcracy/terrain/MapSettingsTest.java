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
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/**
 * Test {@link MapSettings}.
 */
final class MapSettingsTest
{
    /**
     * Create the test.
     */
    MapSettingsTest()
    {
        super();
    }

    /**
     * Test that values out of their limits are refused.
     */
    @Test
    void testLimits()
    {
        final Exposure east = Exposure.EAST;
        assertEquals(9L, MapSettings.of(9).seed());
        assertThrows(IllegalArgumentException.class, () -> new MapSettings(1, 0, 80, 0.5, 0.5, 0.5, east));
        assertThrows(IllegalArgumentException.class, () -> new MapSettings(1, 2500, 0, 0.5, 0.5, 0.5, east));
        assertThrows(IllegalArgumentException.class, () -> new MapSettings(1, 2500, 80, 1.1, 0.5, 0.5, east));
        assertThrows(IllegalArgumentException.class, () -> new MapSettings(1, 2500, 80, 0.5, -0.1, 0.5, east));
        assertThrows(IllegalArgumentException.class, () -> new MapSettings(1, 2500, 80, 0.5, 0.5, 2, east));
        assertThrows(IllegalArgumentException.class, () -> new MapSettings(1, 2500, 80, 0.5, 0.5, 0.5, null));
    }
}
