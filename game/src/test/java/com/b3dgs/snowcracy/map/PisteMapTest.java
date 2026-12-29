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
package com.b3dgs.snowcracy.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.overlay.MapOverlay;
import com.b3dgs.snowcracy.strings.Strings;
import com.b3dgs.snowcracy.terrain.MapSettings;

/**
 * Test {@link PisteMap}.
 */
final class PisteMapTest
{
    /**
     * Create the test.
     */
    PisteMapTest()
    {
        super();
    }

    /**
     * Test that a map gives its resort and its picture, the same resort at every size.
     */
    @Test
    void testMap()
    {
        final PisteMap map = new PisteMap(MapSettings.of(5));
        final MapOverlay overlay = new MapOverlay(Fonts.load(Game.createResources()),
                                                  Strings.load(Game.createResources(), Strings.REFERENCE));
        assertTrue(map.getResort().lifts().size() >= 9);
        assertEquals(960 * 540, map.paint(960, 540, overlay).length);
        assertEquals(1200 * 800, map.paint(1200, 800, overlay).length);
    }
}
