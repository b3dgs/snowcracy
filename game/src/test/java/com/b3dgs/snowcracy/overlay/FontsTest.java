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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.strings.Strings;

/**
 * Test {@link Fonts}.
 */
final class FontsTest
{
    /** The fonts. */
    private final Fonts fonts = Fonts.load(Game.createResources());

    /**
     * Create the test.
     */
    FontsTest()
    {
        super();
    }

    /**
     * Test that every font draws every character of the texts.
     */
    @Test
    void testEveryCharacter()
    {
        for (final OutlineFont font : List.of(fonts.regular(), fonts.bold(), fonts.italic()))
        {
            for (final char letter : Strings.FONT_CHARACTERS.toCharArray())
            {
                assertTrue(font.has(letter), () -> "Letter " + letter);
                assertTrue(letter == ' ' || font.getOutline(letter).size() > 2, () -> "Letter " + letter);
            }
        }
    }

    /**
     * Test the width of a text, and the sign drawn for a letter a font does not have.
     */
    @Test
    void testWidth()
    {
        final OutlineFont font = fonts.regular();
        assertEquals(font.getWidth("a", 20) + font.getWidth("b", 20), font.getWidth("ab", 20), 1.0E-9);
        assertEquals(font.getWidth("ab", 20) * 2, font.getWidth("ab", 40), 1.0E-9);
        assertTrue(font.getAscent(20) > 10 && font.getAscent(20) < 25);
        assertFalse(font.has('\u4e2d'));
        assertEquals(font.getOutline('?'), font.getOutline('\u4e2d'));
    }
}
