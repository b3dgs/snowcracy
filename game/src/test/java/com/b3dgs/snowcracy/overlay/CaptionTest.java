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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.Game;

/**
 * Test {@link Caption}.
 */
final class CaptionTest
{
    /**
     * Create the test.
     */
    CaptionTest()
    {
        super();
    }

    /**
     * Test that the text is on its ground, with a margin.
     */
    @Test
    void testCaption()
    {
        final int ground = 0xFF102030;
        final OutlineFont font = Fonts.load(Game.createResources()).bold();
        final Caption caption = new Caption(font, "Snow", 20, ground);
        final int[] pixels = caption.getPixels();

        assertEquals(caption.getWidth() * caption.getHeight(), pixels.length);
        assertTrue(caption.getWidth() > font.getWidth("Snow", 20) + 30);
        assertEquals(ground, pixels[0]);
        assertEquals(ground, pixels[pixels.length - 1]);
        assertTrue(Arrays.stream(pixels).filter(color -> color == Sheet.WHITE).count() > 50);
    }
}
