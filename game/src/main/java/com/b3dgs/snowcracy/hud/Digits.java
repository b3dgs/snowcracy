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
package com.b3dgs.snowcracy.hud;

import java.util.List;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.calendar.DayHours;
import com.b3dgs.snowcracy.overlay.Caption;
import com.b3dgs.snowcracy.overlay.Fonts;

/**
 * Draws hours from one picture of all the digits: a clock may change at each frame without another picture. Each digit
 * takes the same width, so that nothing moves.
 */
final class Digits
{
    /** The signs of the picture. */
    private static final String SIGNS = "0123456789:-";
    /** The index of the sign between the hours and the minutes. */
    private static final int COLON = 10;
    /** The index of the sign that stands for a digit when there is no hour. */
    private static final int DASH = 11;
    /** The base of the digits. */
    private static final int TEN = 10;
    /** The digits of an hour with its minutes. */
    private static final int COUNT = 4;

    /** The fonts. */
    private final Fonts fonts;
    /** The picture of the signs. */
    private final Label label;
    /** The first column of each sign in the picture, then the one after the last, in pixels. */
    private final int[] starts = new int[SIGNS.length() + 1];
    /** The width of the widest digit, in pixels. */
    private int widest;

    /**
     * Create the digits.
     * 
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     */
    Digits(TextureStore textures, Fonts fonts)
    {
        super();
        this.fonts = fonts;
        label = new Label(textures, fonts);
    }

    /**
     * Make the picture.
     * 
     * @param size The size of the letters, in pixels.
     */
    void show(int size)
    {
        // Spaces keep the signs apart: each one is cut out of the picture.
        final StringBuilder text = new StringBuilder();
        widest = 0;
        starts[0] = getEnd("", size) - 1;
        for (int i = 0; i < SIGNS.length(); i++)
        {
            text.append(SIGNS.charAt(i));
            final int end = getEnd(text.toString(), size);
            text.append(' ');
            starts[i + 1] = getEnd(text.toString(), size) - 1;
            if (i < COLON)
            {
                widest = Math.max(widest, end - starts[i]);
            }
        }
        label.show(List.of(text.toString()), size, Hud.PLATE, Hud.TEXT);
    }

    /**
     * Get the width of an hour.
     * 
     * @return The width, in pixels.
     */
    int getWidth()
    {
        return COUNT * widest + getColumns(COLON);
    }

    /**
     * Get the height.
     * 
     * @return The height, in pixels.
     */
    int getHeight()
    {
        return label.getHeight();
    }

    /**
     * Draw an hour.
     * 
     * @param commands The frame.
     * @param minute The minutes since midnight, under 0 for no hour: dashes stand for it.
     * @param x The first column, in pixels.
     * @param y The first line, in pixels.
     */
    void draw(CommandBuffer commands, int minute, double x, double y)
    {
        final boolean none = minute < 0;
        final int hours = minute / DayHours.MINUTES;
        final int minutes = minute % DayHours.MINUTES;
        double column = x;
        column = drawSign(commands, none ? DASH : hours / TEN, column, y);
        column = drawSign(commands, none ? DASH : hours % TEN, column, y);
        column = drawSign(commands, COLON, column, y);
        column = drawSign(commands, none ? DASH : minutes / TEN, column, y);
        drawSign(commands, none ? DASH : minutes % TEN, column, y);
    }

    /**
     * Release the picture.
     */
    void close()
    {
        label.close();
    }

    /**
     * Get the column after a text in the picture.
     * 
     * @param text The text.
     * @param size The size of the letters, in pixels.
     * @return The column, in pixels.
     */
    private int getEnd(String text, int size)
    {
        // The same margin is before the text and after it.
        return Caption.getWidth(fonts, List.of(text), size) - size;
    }

    /**
     * Get the width a sign takes.
     * 
     * @param sign The index of the sign.
     * @return The width, in pixels.
     */
    private int getColumns(int sign)
    {
        return sign == COLON ? starts[COLON + 1] - starts[COLON] : widest;
    }

    /**
     * Draw a sign in the middle of its place.
     * 
     * @param commands The frame.
     * @param sign The index of the sign.
     * @param x The first column of its place, in pixels.
     * @param y The first line, in pixels.
     * @return The column after it, in pixels.
     */
    private double drawSign(CommandBuffer commands, int sign, double x, double y)
    {
        final int width = Math.min(getColumns(sign), starts[sign + 1] - starts[sign]);
        final double shift = Math.floor((getColumns(sign) - width) / 2.0);
        label.drawPart(commands, starts[sign], width, (float) (x + shift), (float) y);
        return x + getColumns(sign);
    }
}
