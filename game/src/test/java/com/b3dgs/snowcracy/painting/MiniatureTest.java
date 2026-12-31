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
package com.b3dgs.snowcracy.painting;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.numeric.CountedPause;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.terrain.Area;

/**
 * Test {@link Miniature}.
 */
final class MiniatureTest
{
    /**
     * Create the test.
     */
    MiniatureTest()
    {
        super();
    }

    /**
     * Test that each mountain has its own picture, opaque and always the same.
     */
    @Test
    void testPictures()
    {
        final Set<Integer> pictures = new HashSet<>();
        for (final Area area : Area.values())
        {
            final int[] pixels = Miniature.paint(area.createSettings(38), Pause.NONE);
            assertEquals(Miniature.WIDTH * Miniature.HEIGHT, pixels.length);
            assertTrue(Arrays.stream(pixels).allMatch(pixel -> pixel >>> 24 == 0xFF));
            pictures.add(Integer.valueOf(Arrays.hashCode(pixels)));
        }
        assertEquals(Area.values().length, pictures.size());
        assertArrayEquals(Miniature.paint(Area.BOWL.createSettings(1), Pause.NONE),
                          Miniature.paint(Area.BOWL.createSettings(2), Pause.NONE));
    }

    /**
     * Test that a picture of another size takes the mean of the colors.
     */
    @Test
    void testResize()
    {
        final int[] picture = new int[Miniature.WIDTH * Miniature.HEIGHT];
        for (int i = 0; i < picture.length; i++)
        {
            picture[i] = i % 2 == 0 ? 0xFF204060 : 0xFF406080;
        }
        for (final int pixel : Miniature.resize(picture, Miniature.WIDTH / 2, Miniature.HEIGHT / 2))
        {
            assertEquals(0xFF305070, pixel);
        }
        assertArrayEquals(picture, Miniature.resize(picture, Miniature.WIDTH, Miniature.HEIGHT));
        assertEquals(500 * 300, Miniature.resize(picture, 500, 300).length);
    }

    /**
     * Test that a page with one thread stays alive while a picture is painted.
     */
    @Test
    void testPauses()
    {
        final CountedPause pause = new CountedPause();
        Miniature.paint(Area.CONE.createSettings(1), pause.get());
        assertTrue(pause.getCount() > 2 * Miniature.WIDTH, () -> "Pauses " + pause.getCount());
    }
}
