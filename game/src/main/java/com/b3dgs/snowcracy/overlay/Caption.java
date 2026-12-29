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

/**
 * A line of text on a plain ground, for what is shown over or instead of the map.
 */
public final class Caption
{
    /** The space around the text, in shares of the size of the letters. */
    private static final double MARGIN = 1.0;
    /** The line under the letters, in shares of their size from the top. */
    private static final double BASE = 1.75;
    /** The height, in shares of the size of the letters. */
    private static final double TALLNESS = 3.2;

    /** The width, in pixels. */
    private final int width;
    /** The height, in pixels. */
    private final int height;
    /** The pixels, row by row, opaque. */
    private final int[] pixels;

    /**
     * Create the picture of a text.
     * 
     * @param font The font.
     * @param text The text.
     * @param size The size of the letters, in pixels.
     * @param ground The opaque color behind the text.
     */
    public Caption(OutlineFont font, String text, double size, int ground)
    {
        super();
        width = (int) Math.ceil(font.getWidth(text, size) + 2 * MARGIN * size);
        height = (int) Math.ceil(TALLNESS * size);
        pixels = new int[width * height];
        Arrays.fill(pixels, ground);
        final Pen pen = new Pen(width, height, pixels);
        double x = MARGIN * size;
        for (int i = 0; i < text.length(); i++)
        {
            pen.fill(font.getOutline(text.charAt(i)), Placement.at(x, BASE * size, size), Sheet.WHITE);
            x += font.getWidth(text.substring(i, i + 1), size);
        }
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
}
