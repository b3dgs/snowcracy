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
import com.b3dgs.snowcracy.overlay.Caption;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.town.TownPlanning;

/**
 * The card of the town: what the visitors use today, or the building chosen or selected. It has one size for all it can
 * show.
 */
final class TownCard
{
    /** The color of the names of the figures. */
    private static final int NAMES_COLOR = 0xFFB9C8E6;
    /** The width of the edge, in letters. */
    private static final double EDGE = 0.12;
    /** The space between the names and the figures, in letters. */
    private static final double SPACE = 1;

    /** The fonts. */
    private final Fonts fonts;
    /** The texts. */
    private final TownCardText text;
    /** The title. */
    private final Label title;
    /** The names of the figures. */
    private final Label names;
    /** The figures. */
    private final Label figures;
    /** The sentence under them. */
    private final Label note;
    /** The first column, in pixels. */
    private double x;
    /** The first line, in pixels. */
    private double y;
    /** The width, in pixels. */
    private double width;
    /** The height, in pixels. */
    private double height;
    /** The size of the letters, in pixels. */
    private int letter;

    /**
     * Create the card.
     * 
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param strings The texts.
     */
    TownCard(TextureStore textures, Fonts fonts, StringTable strings)
    {
        super();
        this.fonts = fonts;
        text = new TownCardText(strings);
        title = new Label(textures, fonts);
        names = new Label(textures, fonts);
        figures = new Label(textures, fonts);
        note = new Label(textures, fonts);
    }

    /**
     * Show the town.
     * 
     * @param planning What the player does in the town.
     * @param season The days.
     * @param size The size of the letters, in pixels.
     */
    void show(TownPlanning planning, Season season, int size)
    {
        text.read(planning, season);
        title.show(List.of(text.getTitle()), size, Hud.PLATE, Hud.TEXT);
        names.show(text.getNames(), size, Hud.PLATE, NAMES_COLOR);
        figures.showFigures(text.getFigures(), size, Hud.PLATE, Hud.TEXT);
        note.show(List.of(text.getNote()), size, Hud.PLATE, Hud.TEXT);
        height = (double) title.getHeight() + names.getHeight() + note.getHeight();
        if (size != letter)
        {
            // One size for all it can show, so that it does not change under the eyes.
            letter = size;
            final double figure = Caption.getWidth(fonts, text.getWidestFigures(), size);
            width = Math.max(Caption.getWidth(fonts, text.getSentences(), size),
                             Caption.getWidth(fonts, text.getAllNames(), size) + SPACE * size + figure);
        }
    }

    /**
     * Get the width.
     * 
     * @return The width, in pixels.
     */
    double getWidth()
    {
        return width;
    }

    /**
     * Get the least width of what it shows now.
     * 
     * @return The width, in pixels.
     */
    double getLeast()
    {
        return Math.max(Math.max(title.getWidth(), note.getWidth()), (double) names.getWidth() + figures.getWidth());
    }

    /**
     * Give the card its place: at the right under the buttons if there is room, else at the bottom beside them.
     * 
     * @param right The column of its right side under the buttons, in pixels.
     * @param top The line under the buttons, in pixels.
     * @param tools The column before the buttons, in pixels.
     * @param bottom The height of the frame, in pixels.
     */
    void setPlace(double right, double top, double tools, double bottom)
    {
        final boolean under = top + height <= bottom;
        x = Math.floor((under ? right : tools) - width);
        y = Math.floor(under ? top : Math.max(0, bottom - height));
    }

    /**
     * Tell whether a point is on the card.
     * 
     * @param pointer The column of the point, in pixels.
     * @param line Its line, in pixels.
     * @return <code>true</code> if it is.
     */
    boolean contains(double pointer, double line)
    {
        return pointer >= x && pointer < x + width && line >= y && line < y + height;
    }

    /**
     * Draw the card.
     * 
     * @param commands The frame.
     * @param shapes Draws the plates.
     */
    void draw(CommandBuffer commands, Shapes shapes)
    {
        final double edge = Math.ceil(EDGE * letter);
        shapes.color(Hud.TEXT)
              .fillRectangle(commands,
                             (float) (x - edge),
                             (float) (y - edge),
                             (float) (width + 2 * edge),
                             (float) (height + 2 * edge));
        shapes.color(Hud.PLATE).fillRectangle(commands, (float) x, (float) y, (float) width, (float) height);
        title.draw(commands, (float) x, (float) y);
        final double line = y + title.getHeight();
        names.draw(commands, (float) x, (float) line);
        figures.draw(commands, (float) (x + width - figures.getWidth()), (float) line);
        note.draw(commands, (float) x, (float) (line + names.getHeight()));
    }

    /**
     * Release the textures.
     */
    void close()
    {
        title.close();
        names.close();
        figures.close();
        note.close();
    }
}
