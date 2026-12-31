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
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.school.Lessons;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.visitors.Party;

/**
 * The card of the visitors: a picture, a gauge of their satisfaction and their figures. Its size does not change with
 * them.
 */
final class VisitorCard
{
    /** The color of the letters. */
    private static final int WHITE = 0xFFFFFFFF;
    /** The color of the names of the figures. */
    private static final int NAMES_COLOR = 0xFFB9C8E6;
    /** The color of the empty part of the gauge. */
    private static final int EMPTY = 0xFF0A1C3C;
    /** The color of a bad satisfaction. */
    private static final int BAD = 0xFFE0262E;
    /** The color of a satisfaction that could be better. */
    private static final int MIDDLING = 0xFFF5BF2A;
    /** The color of a good satisfaction. */
    private static final int GOOD = 0xFF4CC06A;
    /** The satisfaction from which it is no longer bad. */
    private static final double NOT_BAD = 0.5;
    /** The satisfaction from which it is good. */
    private static final double FINE = 0.75;
    /** The width, in letters. */
    private static final int LETTERS = 26;
    /** The width of the edge, in letters. */
    private static final double EDGE = 0.12;
    /** The height of the gauge, in letters. */
    private static final double GAUGE = 0.5;
    /** The side of a badge, in letters. */
    private static final double BADGE = 5.5;
    /** The opacity of a badge that is not earned yet. */
    private static final double PALE = 0.45;

    /** The texts. */
    private final VisitorText text;
    /** The picture. */
    private final CardPictures pictures;
    /** The badges of the ski school. */
    private final BadgePictures badges;
    /** The party that is followed, <code>null</code> for all the visitors. */
    private Party learner;
    /** The title. */
    private final Label title;
    /** The names of the figures. */
    private final Label names;
    /** The figures. */
    private final Label values;
    /** The sentences under them. */
    private final Label notes;
    /** Whether it is shown. */
    private boolean shown;
    /** Whether there is room for the picture. */
    private boolean pictured;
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
     * Create the card.
     * 
     * @param resources The game resources.
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param strings The texts.
     */
    VisitorCard(Resources resources, TextureStore textures, Fonts fonts, StringTable strings)
    {
        super();
        text = new VisitorText(strings);
        pictures = new CardPictures(resources, textures);
        badges = new BadgePictures(resources, textures);
        title = new Label(textures, fonts);
        names = new Label(textures, fonts);
        values = new Label(textures, fonts);
        notes = new Label(textures, fonts);
    }

    /**
     * Show nothing.
     */
    void hide()
    {
        shown = false;
    }

    /**
     * Show the visitors.
     * 
     * @param season The days.
     * @param party The party that is followed, <code>null</code> for all the visitors.
     * @param size The size of the letters, in pixels.
     */
    void show(Season season, Party party, int size)
    {
        if (party == null)
        {
            text.read(season);
        }
        else
        {
            text.read(party, season.getRules().visitors().school());
        }
        shown = true;
        letter = size;
        learner = party;
        badges.setSize((int) Math.round(BADGE * size));
        title.show(List.of(text.getTitle()), size, Hud.PLATE, WHITE);
        names.show(text.getNames(), size, Hud.PLATE, NAMES_COLOR);
        values.show(text.getValues(), size, Hud.PLATE, WHITE);
        notes.show(text.getNotes(), size, Hud.PLATE, WHITE);
        width = Math.max((double) LETTERS * size, Math.max(title.getWidth(), getLeast()));
        pictures.show(text.getPicture(), (int) width);
        height = title.getHeight() + GAUGE * size + names.getHeight() + notes.getHeight();
    }

    /**
     * Set the place: beside the tools when there is no room under them, and without the picture when it does not fit in
     * the display.
     * 
     * @param right The column after the last one, in pixels.
     * @param top The first line, in pixels.
     * @param tools The column after the last one when it stands beside the tools, in pixels.
     * @param bottom The height of the display, in pixels.
     */
    void setPlace(double right, double top, double tools, double bottom)
    {
        pictured = pictures.getHeight() + height <= bottom;
        height += pictured ? pictures.getHeight() : 0;
        final boolean under = top + height <= bottom;
        x = Math.floor((under ? right : tools) - width);
        y = Math.floor(under ? top : Math.max(0, bottom - height));
    }

    /**
     * Get the least width of the figures and of the sentences.
     * 
     * @return The width, in pixels.
     */
    int getLeast()
    {
        return Math.max(notes.getWidth(), names.getWidth() + values.getWidth());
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
     * Tell whether it is shown.
     * 
     * @return <code>true</code> if it is.
     */
    boolean isShown()
    {
        return shown;
    }

    /**
     * Tell whether a place is on it.
     * 
     * @param column The column, in pixels.
     * @param line The line, in pixels.
     * @return <code>true</code> if it is.
     */
    boolean contains(double column, double line)
    {
        final boolean across = column >= x && column < x + width;
        final boolean down = line >= y && line < y + height;
        return shown && across && down;
    }

    /**
     * Draw the card.
     * 
     * @param commands The frame.
     * @param shapes Draws shapes.
     */
    void draw(CommandBuffer commands, Shapes shapes)
    {
        if (shown)
        {
            final double edge = Math.ceil(EDGE * letter);
            shapes.color(WHITE)
                  .fillRectangle(commands,
                                 (float) (x - edge),
                                 (float) (y - edge),
                                 (float) (width + 2 * edge),
                                 (float) (height + 2 * edge));
            shapes.color(Hud.PLATE).fillRectangle(commands, (float) x, (float) y, (float) width, (float) height);
            double line = y;
            if (pictured)
            {
                pictures.draw(commands, (float) x, (float) y);
                line += pictures.getHeight();
                drawBadge(commands, line);
            }
            title.draw(commands, (float) x, (float) line);
            line += title.getHeight();
            drawGauge(commands, shapes, line);
            line = Math.floor(line + GAUGE * letter);
            names.draw(commands, (float) x, (float) line);
            values.draw(commands, (float) (x + width - values.getWidth()), (float) line);
            notes.draw(commands, (float) x, (float) (line + names.getHeight()));
        }
    }

    /**
     * Draw the last badge the party earned, over the corner of the picture, or pale the one it learns for.
     * 
     * @param commands The frame.
     * @param line The line under the picture, in pixels.
     */
    private void drawBadge(CommandBuffer commands, double line)
    {
        final Lessons lessons = learner == null ? null : learner.getLessons();
        if (lessons != null && (lessons.getPupils() > 0 || lessons.getBadge() != null))
        {
            final boolean earned = lessons.getBadge() != null;
            badges.draw(commands,
                        earned ? lessons.getBadge() : lessons.getCourse(),
                        lessons.getAge(),
                        learner.isBoardClass(),
                        Math.floor(x + width - (BADGE + 1) / 2 * letter),
                        Math.floor(line - letter / 2),
                        earned ? 1 : PALE);
        }
    }

    /**
     * Draw the gauge of the satisfaction.
     * 
     * @param commands The frame.
     * @param shapes Draws shapes.
     * @param line Its first line, in pixels.
     */
    private void drawGauge(CommandBuffer commands, Shapes shapes, double line)
    {
        final double opinion = text.getSatisfaction();
        final double room = width - letter;
        final float left = (float) (x + letter / 2);
        final float thick = (float) (GAUGE * letter);
        final int color;
        if (opinion < NOT_BAD)
        {
            color = BAD;
        }
        else
        {
            color = opinion < FINE ? MIDDLING : GOOD;
        }
        shapes.color(EMPTY).fillRectangle(commands, left, (float) line, (float) room, thick);
        shapes.color(color).fillRectangle(commands, left, (float) line, (float) (room * opinion), thick);
    }

    /**
     * Release the textures.
     */
    void close()
    {
        pictures.close();
        badges.close();
        title.close();
        names.close();
        values.close();
        notes.close();
    }
}
