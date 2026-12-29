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
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.weather.Sky;
import com.b3dgs.snowcracy.weather.Weather;
import com.b3dgs.snowcracy.weather.WeatherSource;

/**
 * The day at the bottom of the map: the date, the snow, what is open, the weather of the next days, and the buttons of
 * the time over it.
 */
final class SeasonPanel
{
    /** The days of the forecast, the current one first. */
    private static final int DAYS = WeatherSource.FORECAST + 1;
    /** The color of the text. */
    private static final int TEXT = 0xFFFFFFFF;
    /** The width of a day of the forecast, in letters. */
    private static final double DAY_WIDTH = 3.6;
    /** The size of a sign, in letters. */
    private static final double SIGN = 2.9;
    /** The line of the middle of the signs, in shares of the height left over the texts. */
    private static final double MIDDLE = 0.6;
    /** The side of a button, in letters. */
    private static final double SIDE = 2.6;
    /** The space around the buttons, in letters. */
    private static final double SPACE = 0.35;

    /** The texts. */
    private final SeasonText lines;
    /** The text of the day. */
    private final Label text;
    /** The texts of the forecast. */
    private final List<Label> labels = new ArrayList<>();
    /** The buttons of the time. */
    private final SpeedBar speeds = new SpeedBar();
    /** Draws the signs. */
    private final WeatherIcon icon = new WeatherIcon();
    /** What the sky does on each day. */
    private final Sky[] skies = new Sky[DAYS];
    /** Whether snow falls on each day, rather than rain. */
    private final boolean[] snows = new boolean[DAYS];
    /** The column of the edge of the map, in pixels. */
    private double edge;
    /** The line under the panel, in pixels. */
    private double bottom;
    /** Whether the panel is at the right. */
    private boolean right;
    /** The first column, in pixels. */
    private double x;
    /** The first line, in pixels. */
    private double y;
    /** The width, in pixels. */
    private double width;
    /** The height, in pixels. */
    private double height;
    /** The size of the letters, in pixels. */
    private double letter = 1;

    /**
     * Create the panel.
     * 
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param strings The texts.
     */
    SeasonPanel(TextureStore textures, Fonts fonts, StringTable strings)
    {
        super();
        lines = new SeasonText(strings);
        text = new Label(textures, fonts);
        for (int i = 0; i < DAYS; i++)
        {
            labels.add(new Label(textures, fonts));
            skies[i] = Sky.CLEAR;
        }
    }

    /**
     * Give the place, before {@link #show(Season, Resort, int)}.
     * 
     * @param column The column of the edge of the panel, in pixels.
     * @param line The line under the panel, in pixels.
     * @param onRight Whether this column is the right edge of the panel.
     */
    void setPlace(double column, double line, boolean onRight)
    {
        edge = column;
        bottom = line;
        right = onRight;
    }

    /**
     * Show the day.
     * 
     * @param season The days.
     * @param resort The resort.
     * @param size The size of the letters, in pixels.
     */
    void show(Season season, Resort resort, int size)
    {
        letter = size;
        text.show(lines.getLines(season, resort), size, Hud.PLATE, TEXT);
        final double middle = SeasonText.getMiddle(season);
        for (int i = 0; i < DAYS; i++)
        {
            final Weather weather = season.getWeather(i);
            skies[i] = weather.sky();
            snows[i] = weather.isSnow(middle);
            labels.get(i).show(lines.getForecast(season, i), size, Hud.PLATE, TEXT);
        }
        width = text.getWidth() + (DAYS * DAY_WIDTH + 1) * size;
        height = text.getHeight();
        x = Math.floor(right ? edge - width : edge);
        y = Math.floor(bottom - height);
        final double side = Math.floor(SIDE * size);
        final double gap = Math.ceil(SPACE * size);
        final double start = right ? x + width - SpeedBar.getWidth(side, gap) : x;
        speeds.setPlace(Math.floor(start), y - gap - side, side, gap);
        speeds.setUsed(season.isPaused(), season.getSpeed());
    }

    /**
     * Find the button at a point.
     * 
     * @param column The column, in pixels.
     * @param line The line, in pixels.
     * @return What it asks, <code>null</code> if there is none.
     */
    Command find(double column, double line)
    {
        return speeds.find(column, line);
    }

    /**
     * Tell whether a point is on the panel.
     * 
     * @param column The column, in pixels.
     * @param line The line, in pixels.
     * @return <code>true</code> if it is.
     */
    boolean contains(double column, double line)
    {
        return column >= x && column < x + width && line >= y && line < y + height;
    }

    /**
     * Draw the panel and its buttons.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     */
    void draw(CommandBuffer commands, Shapes shapes)
    {
        speeds.draw(commands, shapes);
        shapes.color(Hud.PLATE).fillRectangle(commands, (float) x, (float) y, (float) width, (float) height);
        text.draw(commands, (float) x, (float) y);
        for (int i = 0; i < DAYS; i++)
        {
            final Label label = labels.get(i);
            final double middle = x + text.getWidth() + (i + 1.0 / 2) * DAY_WIDTH * letter;
            final double top = y + height - label.getHeight();
            label.draw(commands, (float) Math.floor(middle - label.getWidth() / 2.0), (float) top);
            icon.draw(commands,
                      shapes,
                      skies[i],
                      snows[i],
                      (float) middle,
                      (float) (y + (top - y) * MIDDLE),
                      (float) (SIGN * letter));
        }
    }

    /**
     * Release the textures.
     */
    void close()
    {
        text.close();
        labels.forEach(Label::close);
    }
}
