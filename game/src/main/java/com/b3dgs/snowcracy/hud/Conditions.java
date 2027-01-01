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
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.weather.Weather;

/**
 * The line under the snow report: the wind at the highest station, the clouds, the fog of the valley, and the skiers on
 * the mountain now. Each has a fixed place, so that the eyes find it again.
 */
final class Conditions
{
    /** The height of the line, in letters. */
    static final double HEIGHT = 1.9;
    /** The line under the letters, in letters. */
    private static final double BASE = 1.35;
    /** The space between a name and its value, in letters. */
    private static final double AFTER = 0.5;
    /** The least space between two figures, in letters. */
    private static final double SPACE = 1;
    /** The strongest wind shown, in kilometers per hour. */
    private static final int MOST_WIND = 199;
    /** The most skiers shown. */
    private static final int MOST_SKIERS = 99_999;
    /** All of something, in percents. */
    private static final int PERCENT = 100;
    /** The color of the names. */
    private static final int FAINT = 0xFFB9C8E6;

    /** The texts. */
    private final StringTable strings;
    /** The fonts. */
    private final Fonts fonts;
    /** The names. */
    private final List<Label> names = new ArrayList<>();
    /** The values. */
    private final List<Label> values = new ArrayList<>();
    /** The room of each figure, in pixels. */
    private final List<Double> rooms = new ArrayList<>();
    /** The least width, in pixels. */
    private double least;
    /** The size of the letters, in pixels. */
    private int letter = 1;

    /**
     * Create the line.
     * 
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param strings The texts.
     */
    Conditions(TextureStore textures, Fonts fonts, StringTable strings)
    {
        super();
        this.strings = strings;
        this.fonts = fonts;
        for (int i = 0; i < getNames().size(); i++)
        {
            names.add(new Label(textures, fonts));
            values.add(new Label(textures, fonts));
        }
    }

    /**
     * Get the names.
     * 
     * @return The names, from the left.
     */
    private List<String> getNames()
    {
        return List.of(strings.get("conditions.wind"),
                       strings.get("conditions.clouds"),
                       strings.get("conditions.fog"),
                       strings.get("conditions.skiers"));
    }

    /**
     * Get the values.
     * 
     * @param wind The gusts, in kilometers per hour.
     * @param clouds The share of the sky under clouds, in percents.
     * @param fog How thick the fog is, in percents.
     * @param skiers The skiers.
     * @return The values, from the left.
     */
    private List<String> getValues(int wind, int clouds, int fog, int skiers)
    {
        final String percent = "unit.percent";
        return List.of(format("unit.speed", Integer.toString(wind)),
                       format(percent, Integer.toString(clouds)),
                       format(percent, Integer.toString(fog)),
                       CardText.group(skiers));
    }

    /**
     * Get a text with its value.
     * 
     * @param key The key of the text.
     * @param value The value.
     * @return The text.
     */
    private String format(String key, String value)
    {
        return strings.append(new StringBuilder(), key, value).toString();
    }

    /**
     * Count the skiers on the lifts and the runs now, each with a ski pass.
     * 
     * @param season The days.
     * @return The skiers, 0 at night and when no run is open.
     */
    static int countSkiers(Season season)
    {
        return season.isNight() ? 0 : season.getVisitors().countSkiers();
    }

    /**
     * Get the values of a day.
     * 
     * @param season The days.
     * @return The values, from the left.
     */
    List<String> getValues(Season season)
    {
        final Weather weather = season.getWeather(0);
        return getValues((int) Math.round(weather.getGusts(season.getSites().top().altitude())),
                         (int) Math.round(weather.sky().getClouds() * PERCENT),
                         (int) Math.round(weather.getFog() * PERCENT),
                         countSkiers(season));
    }

    /**
     * Take the room for the widest values, so that nothing moves when one changes.
     * 
     * @param size The size of the letters, in pixels.
     */
    void measure(int size)
    {
        letter = size;
        rooms.clear();
        final List<String> widest = getValues(MOST_WIND, PERCENT, PERCENT, MOST_SKIERS);
        least = (widest.size() - 1) * SPACE * size;
        for (int i = 0; i < widest.size(); i++)
        {
            final double room = getWidth(getNames().get(i)) + AFTER * size + getWidth(widest.get(i));
            rooms.add(Double.valueOf(room));
            least += room;
        }
    }

    /**
     * Get the least width of the line.
     * 
     * @return The width, in pixels.
     */
    double getWidth()
    {
        return least;
    }

    /**
     * Measure a text.
     * 
     * @param text The text.
     * @return Its width without the space around it, in pixels.
     */
    private double getWidth(String text)
    {
        return (double) CardText.getWidth(fonts, List.of(text), letter) - 2 * letter;
    }

    /**
     * Show the day, after {@link #measure(int)}.
     * 
     * @param season The days.
     */
    void show(Season season)
    {
        final List<String> texts = getNames();
        final List<String> today = getValues(season);
        for (int i = 0; i < texts.size(); i++)
        {
            names.get(i).show(List.of(texts.get(i)), letter, Hud.PLATE, FAINT);
            values.get(i).show(List.of(today.get(i)), letter, Hud.PLATE, Hud.TEXT);
        }
    }

    /**
     * Draw the line.
     * 
     * @param commands The frame.
     * @param x The first column, in pixels.
     * @param y The first line, in pixels.
     * @param width The width to fill, in pixels.
     */
    void draw(CommandBuffer commands, double x, double y, double width)
    {
        double taken = 0;
        for (final Double room : rooms)
        {
            taken += room.doubleValue();
        }
        final double gap = (width - taken) / (rooms.size() - 1);
        double column = x;
        for (int i = 0; i < rooms.size(); i++)
        {
            final Label name = names.get(i);
            name.drawLine(commands, column, y + BASE * letter);
            values.get(i).drawLine(commands, column + name.getTextWidth() + AFTER * letter, y + BASE * letter);
            column += rooms.get(i).doubleValue() + gap;
        }
    }

    /**
     * Release the textures.
     */
    void close()
    {
        names.forEach(Label::close);
        values.forEach(Label::close);
    }
}
