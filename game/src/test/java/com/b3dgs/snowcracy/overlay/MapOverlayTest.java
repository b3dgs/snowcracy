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
package com.b3dgs.snowcracy.overlay;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.ResortPlanner;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.strings.Strings;
import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.terrain.MapSettings;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Test {@link MapOverlay}.
 */
final class MapOverlayTest
{
    /** The ground of the checks. */
    private static final Terrain TERRAIN = new Terrain(MapSettings.of(38));
    /** The view of the checks. */
    private static final Panorama PANORAMA = new Panorama(TERRAIN, 960, 600);
    /** The resort of the checks. */
    private static final Resort RESORT = new ResortPlanner(TERRAIN, PANORAMA).plan();

    /**
     * Draw a resort on a plain picture.
     * 
     * @param resort The resort.
     * @param language The language of the names.
     * @return The pixels.
     */
    private static int[] draw(Resort resort, String language)
    {
        final int[] pixels = new int[PANORAMA.getWidth() * PANORAMA.getHeight()];
        Arrays.fill(pixels, 0xFFE0E8F0);
        final StringTable strings = Strings.load(Game.createResources(), language);
        new MapOverlay(Fonts.load(Game.createResources()), strings).draw(PANORAMA, resort, Exposure.EAST, pixels);
        return pixels;
    }

    /**
     * Create the test.
     */
    MapOverlayTest()
    {
        super();
    }

    /**
     * Test that the runs have the color of their grade, and that all the pixels stay opaque.
     */
    @Test
    void testColors()
    {
        final int[] pixels = draw(RESORT, "en");
        assertTrue(Arrays.stream(pixels).allMatch(color -> color >>> 24 == 0xFF));
        for (final Run run : RESORT.runs())
        {
            assertTrue(Arrays.stream(pixels).anyMatch(color -> color == run.grade().getColor()));
        }
    }

    /**
     * Test that the same map is the same picture, and another one in another language.
     */
    @Test
    void testLanguages()
    {
        final int[] pixels = draw(RESORT, "en");
        assertArrayEquals(pixels, draw(RESORT, "en"));
        assertFalse(Arrays.equals(pixels, draw(RESORT, "de")));
    }

    /**
     * Test that a resort with its town only is drawn.
     */
    @Test
    void testWithoutLift()
    {
        final Resort resort = new Resort(RESORT.name(),
                                         RESORT.stations().subList(0, 1),
                                         List.of(),
                                         List.of(),
                                         List.of(),
                                         RESORT.town(),
                                         List.of());
        assertFalse(Arrays.equals(draw(RESORT, "en"), draw(resort, "en")));
    }
}
