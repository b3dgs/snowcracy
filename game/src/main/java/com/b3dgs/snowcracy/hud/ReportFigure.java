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
import com.b3dgs.snowcracy.hud.SeasonText.Figure;
import com.b3dgs.snowcracy.overlay.Fonts;

/**
 * A figure of the snow report: its value in large letters, its name and what is told under it in small ones.
 */
final class ReportFigure
{
    /** The size of the value, in letters. */
    private static final double LARGE = 1.6;
    /** The space between the value and a name after it, in letters. */
    private static final double AFTER = 0.5;
    /** The line of a name over the value, in letters. */
    private static final double NAME_LINE = 1.45;
    /** The line of the value under a name, in letters. */
    private static final double VALUE_LINE = 3.3;
    /** The line of the detail under both. */
    private static final double DETAIL_LINE = 4.85;
    /** The line of the value without a name over it. */
    private static final double FIRST = 1.7;
    /** The line of the detail then. */
    private static final double SECOND = 3.1;

    /** The fonts. */
    private final Fonts fonts;
    /** The name. */
    private final Label name;
    /** The value. */
    private final Label value;
    /** The detail. */
    private final Label detail;
    /** Whether the name is over the value, rather than after it. */
    private final boolean over;
    /** The size of the small letters, in pixels. */
    private int letter = 1;
    /** The room for the widest figure, in pixels. */
    private double width;

    /**
     * Create the figure.
     * 
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param over Whether the name is over the value, rather than after it.
     */
    ReportFigure(TextureStore textures, Fonts fonts, boolean over)
    {
        super();
        this.fonts = fonts;
        this.over = over;
        name = new Label(textures, fonts);
        value = new Label(textures, fonts);
        detail = new Label(textures, fonts);
    }

    /**
     * Take the room for the widest figure, so that nothing moves when it changes.
     * 
     * @param widest The figures.
     * @param size The size of the small letters, in pixels.
     */
    void measure(List<Figure> widest, int size)
    {
        letter = size;
        width = 0;
        for (final Figure figure : widest)
        {
            final double names = getWidth(figure.label(), size);
            final double values = getWidth(figure.value(), getLarge());
            final double first = over ? Math.max(names, values) : values + AFTER * size + names;
            width = Math.max(width, Math.max(first, getWidth(figure.detail(), size)));
        }
    }

    /**
     * Measure a text.
     * 
     * @param text The text.
     * @param size The size of its letters, in pixels.
     * @return Its width without the space around it, in pixels.
     */
    private double getWidth(String text, int size)
    {
        return (double) CardText.getWidth(fonts, List.of(text), size) - 2 * size;
    }

    /**
     * Get the size of the large letters.
     * 
     * @return The size, in pixels.
     */
    private int getLarge()
    {
        return (int) Math.round(LARGE * letter);
    }

    /**
     * Get the room for the widest figure.
     * 
     * @return The width, in pixels.
     */
    double getWidth()
    {
        return width;
    }

    /**
     * Show a figure, after {@link #measure(List, int)}.
     * 
     * @param figure The figure.
     * @param ground The color behind it.
     * @param color The color of the value.
     * @param faint The color of the rest.
     */
    void show(Figure figure, int ground, int color, int faint)
    {
        name.show(List.of(figure.label()), letter, ground, faint);
        value.show(List.of(figure.value()), getLarge(), ground, color);
        detail.show(List.of(figure.detail()), letter, ground, faint);
    }

    /**
     * Draw the figure.
     * 
     * @param commands The frame.
     * @param x The first column, in pixels.
     * @param y The first line, in pixels.
     */
    void draw(CommandBuffer commands, double x, double y)
    {
        if (over)
        {
            // The ground of the value goes under the tails of the name.
            value.drawLine(commands, x, y + VALUE_LINE * letter);
            name.drawLine(commands, x, y + NAME_LINE * letter);
            detail.drawLine(commands, x, y + DETAIL_LINE * letter);
        }
        else
        {
            value.drawLine(commands, x, y + FIRST * letter);
            name.drawLine(commands, x + value.getTextWidth() + AFTER * letter, y + FIRST * letter);
            detail.drawLine(commands, x, y + SECOND * letter);
        }
    }

    /**
     * Release the textures.
     */
    void close()
    {
        name.close();
        value.close();
        detail.close();
    }
}
