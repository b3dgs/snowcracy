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

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * A font whose letters are shapes, so that a text can follow a line at any size. Its file is written by
 * <code>scripts/export-font.py</code>.
 */
final class OutlineFont
{
    /** The largest file, in bytes. */
    private static final int LIMIT = 256 * 1024;
    /** The base of the code of a letter. */
    private static final int HEXADECIMAL = 16;
    /** Between two lines. */
    private static final String LINE = "\n";
    /** Between two words of a line. */
    private static final String SPACE = " ";
    /** Drawn for a letter the font does not have. */
    private static final char UNKNOWN = '?';

    /** The letters. */
    private final Map<Character, Glyph> glyphs = new TreeMap<>();
    /** The height over the base line for a size of 1. */
    private final double ascent;

    /**
     * Read a font.
     * 
     * @param resources The files of the game.
     * @param key The key of the font.
     */
    OutlineFont(Resources resources, ResourceKey key)
    {
        super();
        final String text = new String(resources.readBytes(key, LIMIT), StandardCharsets.US_ASCII);
        final int start = text.indexOf(LINE);
        final int second = text.lastIndexOf(SPACE, start);
        final double scale = 1 / Double.parseDouble(text.substring(text.indexOf(SPACE) + 1, second));
        ascent = Double.parseDouble(text.substring(second + 1, start)) * scale;
        for (final String line : text.substring(start + 1).split(LINE))
        {
            final String[] words = line.split(SPACE);
            final char letter = (char) Integer.parseInt(words[0], HEXADECIMAL);
            glyphs.put(Character.valueOf(letter), new GlyphReader(words, scale).read());
        }
    }

    /**
     * Get the height over the base line.
     * 
     * @param size The size of the letters, in pixels.
     * @return The height, in pixels.
     */
    double getAscent(double size)
    {
        return ascent * size;
    }

    /**
     * Get the width of a text.
     * 
     * @param text The text.
     * @param size The size of the letters, in pixels.
     * @return The width, in pixels.
     */
    double getWidth(String text, double size)
    {
        return text.chars().mapToDouble(letter -> getGlyph((char) letter).advance).sum() * size;
    }

    /**
     * Tell whether the font has a letter.
     * 
     * @param letter The letter.
     * @return <code>true</code> if it has.
     */
    boolean has(char letter)
    {
        return glyphs.containsKey(Character.valueOf(letter));
    }

    /**
     * Get the shape of a letter.
     * 
     * @param letter The letter.
     * @return Its shape for a size of 1, from the base line, a question mark if the font does not have it.
     */
    Outline getOutline(char letter)
    {
        return getGlyph(letter).outline;
    }

    /**
     * Get a letter.
     * 
     * @param letter The letter.
     * @return The letter, a question mark if the font does not have it.
     */
    private Glyph getGlyph(char letter)
    {
        final Glyph glyph = glyphs.get(Character.valueOf(letter));
        return glyph == null ? glyphs.get(Character.valueOf(UNKNOWN)) : glyph;
    }

    /**
     * A letter.
     * 
     * @param advance The way to the next letter for a size of 1.
     * @param outline Its shape for a size of 1.
     */
    record Glyph(double advance, Outline outline)
    {
        // Values only.
    }
}
