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

import java.util.Arrays;
import java.util.List;

/**
 * A text on a plain ground, for what is shown over or instead of the map.
 */
public final class Caption
{
    /** The space around the text, in shares of the size of the letters. */
    private static final double MARGIN = 1.0;
    /** The line under the letters, in shares of their size from the top. */
    private static final double BASE = 1.75;
    /** The height of one line, in shares of the size of the letters. */
    private static final double TALLNESS = 3.2;
    /** The height of one line without room for a sign of progress. */
    private static final double PLAIN = 2.5;
    /** The line under the letters of the first line then, in shares of their size from the top. */
    private static final double PLAIN_BASE = 1.61;
    /** The middle of a letter over its base, in shares of its size. */
    private static final double HALF_LETTER = 0.36;
    /** The height of each other line, in shares of the size of the letters. */
    private static final double LINE = 1.6;

    /** The width, in pixels. */
    private final int width;
    /** The height, in pixels. */
    private final int height;
    /** The pixels, row by row, opaque. */
    private final int[] pixels;

    /**
     * Create the picture of a line of text in white.
     * 
     * @param font The font.
     * @param text The text.
     * @param size The size of the letters, in pixels.
     * @param ground The opaque color behind the text.
     */
    public Caption(OutlineFont font, String text, double size, int ground)
    {
        this(font, List.of(text), size, new Colors(ground, Sheet.WHITE), TALLNESS, false);
    }

    /**
     * Create the picture of a text, in the middle of the height.
     * 
     * @param font The font.
     * @param lines The lines of the text.
     * @param size The size of the letters, in pixels.
     * @param ground The opaque color behind the text.
     * @param color The color of the letters.
     */
    public Caption(OutlineFont font, List<String> lines, double size, int ground, int color)
    {
        this(font, lines, size, new Colors(ground, color), PLAIN, false);
    }

    /**
     * Create the picture of a text, in the middle of the height.
     * 
     * @param font The font.
     * @param lines The lines of the text.
     * @param size The size of the letters, in pixels.
     * @param ground The opaque color behind the text.
     * @param color The color of the letters.
     * @param right Whether the lines end at the same column, for figures.
     */
    public Caption(OutlineFont font, List<String> lines, double size, int ground, int color, boolean right)
    {
        this(font, lines, size, new Colors(ground, color), PLAIN, right);
    }

    /**
     * Create the picture of a text.
     * 
     * @param font The font.
     * @param lines The lines of the text.
     * @param size The size of the letters, in pixels.
     * @param colors The colors.
     * @param tallness The height of one line, in shares of the size of the letters.
     * @param right Whether the lines end at the same column.
     */
    private Caption(OutlineFont font,
                    List<String> lines,
                    double size,
                    Colors colors,
                    double tallness,
                    boolean right)
    {
        super();
        width = measure(font, lines, size);
        height = getHeight(tallness, lines.size(), size);
        pixels = new int[width * height];
        Arrays.fill(pixels, colors.ground);
        final Pen pen = new Pen(width, height, pixels);
        double y = (tallness < TALLNESS ? PLAIN_BASE : BASE) * size;
        for (final String line : lines)
        {
            double x = right ? width - MARGIN * size - font.getWidth(line, size) : MARGIN * size;
            for (int i = 0; i < line.length(); i++)
            {
                pen.fill(font.getOutline(line.charAt(i)), Placement.at(x, y, size), colors.letters);
                x += font.getWidth(line.substring(i, i + 1), size);
            }
            y += LINE * size;
        }
    }

    /**
     * Get the line under the letters of the first line of a text in the middle of the height.
     * 
     * @param size The size of the letters, in pixels.
     * @return The line from the top, in pixels.
     */
    public static double getBase(double size)
    {
        return PLAIN_BASE * size;
    }

    /**
     * Get the height of a text in the middle of the height, without making its picture.
     * 
     * @param lines The lines of the text.
     * @param size The size of the letters, in pixels.
     * @return The height, in pixels.
     */
    public static int getHeight(int lines, double size)
    {
        return getHeight(PLAIN, lines, size);
    }

    /**
     * Get the height of a text.
     * 
     * @param tallness The height of one line, in shares of the size of the letters.
     * @param lines The lines of the text.
     * @param size The size of the letters, in pixels.
     * @return The height, in pixels.
     */
    private static int getHeight(double tallness, int lines, double size)
    {
        return (int) Math.ceil((tallness + LINE * (lines - 1)) * size);
    }

    /**
     * Get the place of a line in a text of several lines.
     * 
     * @param line The number of the line, from 0.
     * @param size The size of the letters, in pixels.
     * @return The middle of its letters, from the top, in pixels.
     */
    public static double getMiddle(int line, double size)
    {
        return (BASE - HALF_LETTER + LINE * line) * size;
    }

    /**
     * Get the width of a text in bold with the space around it, without making its picture.
     * 
     * @param fonts The fonts.
     * @param lines The lines of the text.
     * @param size The size of the letters, in pixels.
     * @return The width of the longest line, in pixels.
     */
    public static int getWidth(Fonts fonts, List<String> lines, double size)
    {
        return measure(fonts.bold(), lines, size);
    }

    /**
     * Get the width of a text with the space around it.
     * 
     * @param font The font.
     * @param lines The lines of the text.
     * @param size The size of the letters, in pixels.
     * @return The width of the longest line, in pixels.
     */
    private static int measure(OutlineFont font, List<String> lines, double size)
    {
        double widest = 0;
        for (final String line : lines)
        {
            widest = Math.max(widest, font.getWidth(line, size));
        }
        return (int) Math.ceil(widest + 2 * MARGIN * size);
    }

    /**
     * Get the width.
     * 
     * @return The width, in pixels.
     */
    public int getWidth()
    {
        return width;
    }

    /**
     * Get the height: the text is over the middle, with room for a sign of progress under it.
     * 
     * @return The height, in pixels.
     */
    public int getHeight()
    {
        return height;
    }

    /**
     * Get the pixels.
     * 
     * @return The pixels, row by row, opaque.
     */
    public int[] getPixels()
    {
        return pixels.clone();
    }

    /**
     * The colors of a text.
     * 
     * @param ground The color behind the letters.
     * @param letters The color of the letters.
     */
    private record Colors(int ground, int letters)
    {
        // Values only.
    }
}
