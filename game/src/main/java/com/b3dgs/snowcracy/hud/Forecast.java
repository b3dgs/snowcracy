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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.weather.Sky;
import com.b3dgs.snowcracy.weather.Weather;
import com.b3dgs.snowcracy.weather.WeatherSource;

/**
 * The weather of the day and of the next ones, a sign, the day and its temperature, and beside them the danger of
 * avalanches.
 */
final class Forecast
{
    /** The days, the current one first. */
    private static final int DAYS = WeatherSource.FORECAST + 1;
    /** The width of a day, in letters. */
    private static final double DAY_WIDTH = 3.6;
    /** The least days shown where there is little room. */
    private static final int LEAST = 2;
    /** The size of a sign, in letters. */
    private static final double ICON_SIZE = 2.5;
    /** The middle of the signs, in letters from the top. */
    private static final double MIDDLE = 1.5;
    /** The line of a day under its sign, in letters from the top. */
    private static final double WEEKDAY = 3.7;
    /** The line of its temperature, in letters from the top. */
    private static final double DEGREES_LINE = 5.1;
    /** The color of the days. */
    private static final int FAINT = 0xFFB9C8E6;

    /** The days of the week. */
    private final List<Label> weekdays = new ArrayList<>();
    /** The temperatures. */
    private final List<Label> degrees = new ArrayList<>();
    /** The danger of avalanches. */
    private final DangerSign danger;
    /** Draws the signs. */
    private final WeatherIcon icon = new WeatherIcon();
    /** Draws the shapes of the signs. */
    private final Sign sign = new Sign();
    /** What the sky does on each day. */
    private final Sky[] skies = new Sky[DAYS];
    /** Whether snow falls on each day, rather than rain. */
    private final boolean[] snows = new boolean[DAYS];
    /** The days shown. */
    private int count = DAYS;
    /** The room for the danger of avalanches, in pixels. */
    private double signs;
    /** The size of the letters, in pixels. */
    private int letter = 1;

    /**
     * Create the forecast.
     * 
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param strings The texts.
     */
    Forecast(TextureStore textures, Fonts fonts, StringTable strings)
    {
        super();
        danger = new DangerSign(textures, fonts, strings);
        for (int i = 0; i < DAYS; i++)
        {
            weekdays.add(new Label(textures, fonts));
            degrees.add(new Label(textures, fonts));
            skies[i] = Sky.CLEAR;
        }
    }

    /**
     * Take the room for the longest name of a level, so that nothing moves when it changes.
     * 
     * @param size The size of the letters, in pixels.
     */
    void measure(int size)
    {
        letter = size;
        signs = danger.measure(size);
    }

    /**
     * Keep the days there is room for, after {@link #measure(int)}.
     * 
     * @param room The room, in pixels.
     * @return The width of these days and of the danger of avalanches, in pixels.
     */
    double fit(double room)
    {
        count = Maths.clamp((int) ((room - signs) / (DAY_WIDTH * letter)), LEAST, DAYS);
        return getWidth();
    }

    /**
     * Get the width of the days.
     * 
     * @return The width with the danger of avalanches, in pixels.
     */
    double getWidth()
    {
        return count * DAY_WIDTH * letter + signs;
    }

    /**
     * Show the days, after {@link #fit(double)}.
     * 
     * @param season The days.
     * @param lines The texts.
     */
    void show(Season season, SeasonText lines)
    {
        danger.show(season.getOperation().getDanger());
        final double middle = SeasonText.getMiddle(season);
        for (int i = 0; i < count; i++)
        {
            final Weather weather = season.getWeather(i);
            skies[i] = weather.sky();
            snows[i] = weather.isSnow(middle);
            final List<String> texts = lines.getForecast(season, i);
            weekdays.get(i).show(List.of(texts.get(0)), letter, Hud.PLATE, FAINT);
            degrees.get(i).show(List.of(texts.get(1)), letter, Hud.PLATE, Hud.TEXT);
        }
    }

    /**
     * Draw the days.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param x The first column, in pixels.
     * @param y The first line, in pixels.
     */
    void draw(CommandBuffer commands, Shapes shapes, double x, double y)
    {
        sign.open(commands, shapes);
        for (int i = 0; i < count; i++)
        {
            final double middle = x + (i + 1.0 / 2) * DAY_WIDTH * letter;
            final Label weekday = weekdays.get(i);
            weekday.drawLine(commands, middle - weekday.getTextWidth() / 2.0, y + WEEKDAY * letter);
            final Label degree = degrees.get(i);
            degree.drawLine(commands, middle - degree.getTextWidth() / 2.0, y + DEGREES_LINE * letter);
            sign.start(middle, y + MIDDLE * letter, ICON_SIZE * letter);
            icon.draw(sign, skies[i], snows[i]);
        }
        danger.draw(commands, shapes, x + count * DAY_WIDTH * letter, y);
    }

    /**
     * Release the textures.
     */
    void close()
    {
        weekdays.forEach(Label::close);
        degrees.forEach(Label::close);
        danger.close();
    }
}
