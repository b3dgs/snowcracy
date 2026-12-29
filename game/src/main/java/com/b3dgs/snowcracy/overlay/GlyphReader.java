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

/**
 * Reads the line of a letter.
 */
final class GlyphReader
{
    /** The words of the line. */
    private final String[] words;
    /** The size of a unit of the font. */
    private final double scale;
    /** The index of the next word. */
    private int next = 2;

    /**
     * Create a reader.
     * 
     * @param words The words of the line.
     * @param scale The size of a unit of the font.
     */
    GlyphReader(String[] words, double scale)
    {
        super();
        this.words = words;
        this.scale = scale;
    }

    /**
     * Read the letter.
     * 
     * @return The letter.
     */
    OutlineFont.Glyph read()
    {
        final OutlineBuilder builder = new OutlineBuilder();
        while (next < words.length)
        {
            final String word = words[next];
            next++;
            switch (word)
            {
                case "M" -> builder.move(readNumber(), readNumber());
                case "L" -> builder.line(readNumber(), readNumber());
                case "C" -> readCurve(builder);
                default -> throw new IllegalArgumentException("Unknown part of a letter: " + word);
            }
        }
        return new OutlineFont.Glyph(Double.parseDouble(words[1]) * scale, builder.build(true));
    }

    /**
     * Read a curve.
     * 
     * @param builder The outline to continue.
     */
    private void readCurve(OutlineBuilder builder)
    {
        builder.curve(readNumber(), readNumber(), readNumber(), readNumber(), readNumber(), readNumber());
    }

    /**
     * Read a number.
     * 
     * @return The number, for a size of 1.
     */
    private double readNumber()
    {
        final double number = Double.parseDouble(words[next]) * scale;
        next++;
        return number;
    }
}
