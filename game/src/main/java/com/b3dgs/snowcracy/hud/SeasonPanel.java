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
 * The day at the bottom of the map: the date, the snow, what is open, the weather of the next days, and over it the
 * buttons of the time and the clocks.
 */
final class SeasonPanel
{
    /** The days of the forecast, the current one first. */
    private static final int DAYS = WeatherSource.FORECAST + 1;
    /** The color of the summary. */
    private static final int TEXT = 0xFFFFFFFF;
    /** The width of a day of the forecast, in letters. */
    private static final double DAY_WIDTH = 3.6;
    /** The size of a sign, in letters. */
    private static final double ICON_SIZE = 2.9;
    /** The line of the middle of the signs, in shares of the height left over the texts. */
    private static final double MIDDLE = 0.6;
    /** The highest line of the buttons over the legend, in shares of the height of the display. */
    private static final double HIGHEST = 0.6;

    /** The height of the line of the money, in letters: the texts over it must not cover it. */
    private static final double LINE = 1.95;
    /** The place of the sign of the currency, in letters. */
    private static final double FLAKE = 1.6;
    /** The place of the money after this sign, in letters. */
    private static final double INDENT = 1.5;
    /** The middle of the line of the money, in letters. */
    private static final double FIRST = 1.25;

    /** The texts. */
    private final SeasonText lines;
    /** The text of the day. */
    private final Label summary;
    /** The money. */
    private final Label money;
    /** The texts of the forecast. */
    private final List<Label> labels = new ArrayList<>();
    /** The buttons of the time and the clocks. */
    private final TimeBar time;
    /** Draws the signs. */
    private final WeatherIcon icon = new WeatherIcon();
    /** Draws the shapes of the signs. */
    private final Sign sign = new Sign();
    /** What the sky does on each day. */
    private final Sky[] skies = new Sky[DAYS];
    /** Whether snow falls on each day, rather than rain. */
    private final boolean[] snows = new boolean[DAYS];
    /** The place left by the map. */
    private Place place = new Place(0, false, 0, 0);
    /** The height of the display, in pixels. */
    private double display;
    /** The first column, in pixels. */
    private double x;
    /** The first line, in pixels. */
    private double y;
    /** The width, in pixels. */
    private double width;
    /** The width of the summary and of the money, in pixels. */
    private double texts;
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
        summary = new Label(textures, fonts);
        money = new Label(textures, fonts);
        time = new TimeBar(textures, fonts, strings);
        for (int i = 0; i < DAYS; i++)
        {
            labels.add(new Label(textures, fonts));
            skies[i] = Sky.CLEAR;
        }
    }

    /**
     * Give the height of the display.
     * 
     * @param size The height, in pixels.
     */
    void setDisplay(double size)
    {
        display = size;
    }

    /**
     * Give the place, before {@link #show(Season, Resort, int)}.
     * 
     * @param left The place left by the map.
     */
    void setPlace(Place left)
    {
        place = left;
    }

    /**
     * Give the hours.
     * 
     * @param resort The time at the resort, in minutes since midnight.
     * @param real The time of the player, in minutes since midnight.
     */
    void setTime(int resort, int real)
    {
        time.setTime(resort, real);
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
        summary.show(lines.getLines(season, resort), size, Hud.PLATE, TEXT);
        money.show(List.of(lines.getMoney(season, resort)),
                   size,
                   Hud.PLATE,
                   season.getBudget().getCash() < 0 ? Hud.DEBT : TEXT);
        final double middle = SeasonText.getMiddle(season);
        for (int i = 0; i < DAYS; i++)
        {
            final Weather weather = season.getWeather(i);
            skies[i] = weather.sky();
            snows[i] = weather.isSnow(middle);
            labels.get(i).show(lines.getForecast(season, i), size, Hud.PLATE, TEXT);
        }
        texts = Math.max(summary.getWidth(), money.getWidth() + INDENT * size);
        width = texts + (DAYS * DAY_WIDTH + 1) * size;
        height = summary.getHeight() + LINE * size;
        time.show(season, size);
        x = Math.floor(place.right() ? place.edge() - width : place.edge());
        y = Math.floor(getBottom(height + time.getHeight()) - height);
        time.setPlace(place.right() ? x + width : x, place.right(), y);
    }

    /**
     * Get the line under the panel: under the map if there is room, else over its legend, or on it on a small display.
     * 
     * @param needed The height of the panel, of its buttons and of the space around them, in pixels.
     * @return The line, in pixels.
     */
    private double getBottom(double needed)
    {
        final double line;
        if (display - place.map() >= needed)
        {
            line = place.map() + needed;
        }
        else
        {
            line = place.legend() - needed < HIGHEST * display ? place.map() : place.legend();
        }
        return line;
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
        return time.find(column, line);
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
        final boolean inPanel = column >= x && column < x + width && line >= y && line < y + height;
        return inPanel || time.contains(column, line);
    }

    /**
     * Draw the panel and its buttons.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param hover The light under the pointer.
     */
    void draw(CommandBuffer commands, Shapes shapes, Hover hover)
    {
        time.draw(commands, shapes, hover);
        sign.open(commands, shapes);
        shapes.color(Hud.PLATE).fillRectangle(commands, (float) x, (float) y, (float) width, (float) height);
        // The money is the last line of the summary, after its sign.
        final double line = Math.floor(y + height - money.getHeight());
        money.draw(commands, (float) Math.floor(x + INDENT * letter), (float) line);
        summary.draw(commands, (float) x, (float) y);
        Flake.draw(commands, shapes, x + FLAKE * letter, line + FIRST * letter, letter);
        for (int i = 0; i < DAYS; i++)
        {
            final Label label = labels.get(i);
            final double middle = x + texts + (i + 1.0 / 2) * DAY_WIDTH * letter;
            final double top = y + height - label.getHeight();
            label.draw(commands, (float) Math.floor(middle - label.getWidth() / 2.0), (float) top);
            sign.start(middle, y + (top - y) * MIDDLE, ICON_SIZE * letter);
            icon.draw(sign, skies[i], snows[i]);
        }
    }

    /**
     * Release the textures.
     */
    void close()
    {
        summary.close();
        money.close();
        time.close();
        labels.forEach(Label::close);
    }

    /**
     * The place left by the map.
     * 
     * @param edge The column of the edge of the panel, in pixels.
     * @param right Whether this column is its right edge.
     * @param legend The first line of the legend, in pixels.
     * @param map The line under the map, in pixels.
     */
    record Place(double edge, boolean right, double legend, double map)
    {
        // Values only.
    }
}
