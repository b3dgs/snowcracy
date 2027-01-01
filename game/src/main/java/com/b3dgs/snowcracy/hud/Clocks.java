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

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.calendar.DayHours;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.weather.Sky;

/**
 * The time at the resort, after the sun or the moon, and the real time of the player, each on its plate.
 */
final class Clocks
{
    /** The hour the sun takes the place of the moon. */
    private static final int MORNING = 7;
    /** The hour the moon takes the place of the sun. */
    private static final int EVENING = 19;
    /** The size of the sun and of the moon, in letters. */
    private static final double DISC = 1.7;
    /** The space around what is on a plate, in letters. */
    private static final double MARGIN = 0.7;
    /** The color of the moon. */
    private static final int MOON = 0xFFF2EFD8;
    /** The radius of the moon. */
    private static final double RADIUS = 0.42;
    /** The place of the shadow on the moon. */
    private static final double SHADOW = 0.2;

    /** The texts. */
    private final StringTable strings;
    /** The digits. */
    private final Digits digits;
    /** The text before the real time. */
    private final Label title;
    /** Draws the sun. */
    private final WeatherIcon icon = new WeatherIcon();
    /** Draws the shapes of the signs. */
    private final Sign sign = new Sign();
    /** The time at the resort, in minutes since midnight. */
    private int resort;
    /** The time of the player, in minutes since midnight. */
    private int real;
    /** The first column, in pixels. */
    private double left;
    /** The first line, in pixels. */
    private double top;
    /** The height, in pixels. */
    private double height;
    /** The space between the plates, in pixels. */
    private double space;
    /** The size of the letters, in pixels. */
    private double letter = 1;

    /**
     * Create the clocks.
     * 
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param strings The texts.
     */
    Clocks(TextureStore textures, Fonts fonts, StringTable strings)
    {
        super();
        this.strings = strings;
        digits = new Digits(textures, fonts);
        title = new Label(textures, fonts);
    }

    /**
     * Give the hours.
     * 
     * @param atResort The time at the resort, in minutes since midnight, under 0 for none.
     * @param ofPlayer The time of the player, in minutes since midnight.
     */
    void setTime(int atResort, int ofPlayer)
    {
        resort = atResort;
        real = ofPlayer;
    }

    /**
     * Make the pictures.
     * 
     * @param size The size of the letters, in pixels.
     * @param side The height of the plates, in pixels.
     * @param gap The space between the plates, in pixels.
     */
    void show(int size, double side, double gap)
    {
        letter = size;
        height = side;
        space = gap;
        digits.show(size);
        title.show(List.of(strings.get("clock.real")), size, Hud.PLATE, Hud.TEXT);
    }

    /**
     * Give the place, after {@link #show(int, double, double)}.
     * 
     * @param x The first column, in pixels.
     * @param y The first line, in pixels.
     */
    void setPlace(double x, double y)
    {
        left = x;
        top = y;
    }

    /**
     * Get the width of both plates.
     * 
     * @return The width, in pixels.
     */
    double getWidth()
    {
        return getResortWidth() + space + title.getWidth() + digits.getWidth() + Math.ceil(MARGIN * letter);
    }

    /**
     * Tell whether a point is on the clocks.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return <code>true</code> if it is.
     */
    boolean contains(double x, double y)
    {
        return x >= left && x < left + getWidth() && y >= top && y < top + height;
    }

    /**
     * Draw the clocks.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     */
    void draw(CommandBuffer commands, Shapes shapes)
    {
        final double line = top + Math.floor((height - digits.getHeight()) / 2);
        final double first = getResortWidth();
        final double second = getWidth() - first - space;
        shapes.color(Hud.PLATE);
        shapes.fillRectangle(commands, (float) left, (float) top, (float) first, (float) height);
        shapes.fillRectangle(commands, (float) (left + first + space), (float) top, (float) second, (float) height);
        final double margin = Math.ceil(MARGIN * letter);
        digits.draw(commands, resort, left + first - margin - digits.getWidth(), line);
        title.draw(commands, (float) (left + first + space), (float) line);
        digits.draw(commands, real, left + first + space + title.getWidth(), line);
        sign.open(commands, shapes);
        sign.start(left + margin + DISC * letter / 2, top + height / 2, DISC * letter);
        // The days that fly by have no hour: their light is the one of the middle of the day.
        if (resort < 0 || resort >= MORNING * DayHours.MINUTES && resort < EVENING * DayHours.MINUTES)
        {
            icon.draw(sign, Sky.CLEAR, false);
        }
        else
        {
            sign.color(MOON);
            sign.circle(0, 0, RADIUS);
            sign.color(Hud.PLATE);
            sign.circle(SHADOW, -SHADOW / 2, RADIUS - SHADOW / 2);
        }
    }

    /**
     * Release the pictures.
     */
    void close()
    {
        digits.close();
        title.close();
    }

    /**
     * Get the width of the plate of the time at the resort.
     * 
     * @return The width, in pixels.
     */
    private double getResortWidth()
    {
        return Math.ceil((DISC + 2 * MARGIN + MARGIN) * letter) + digits.getWidth();
    }
}
