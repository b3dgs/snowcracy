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

/**
 * The card of the people who work there: a line for each one, with their form, their skill and their mood as gauges.
 */
final class StaffCard
{
    /** The color of the text. */
    private static final int WHITE = 0xFFFFFFFF;
    /** The color of what is less important. */
    private static final int NAMES_COLOR = 0xFFB9C8E6;
    /** The color of the empty part of a gauge. */
    private static final int EMPTY = 0xFF2B4478;
    /** The color of a low gauge. */
    private static final int LOW = 0xFFE0262E;
    /** The color of a gauge in between. */
    private static final int MIDDLING = 0xFFF5B51E;
    /** The color of a high gauge. */
    private static final int HIGH = 0xFF4CC06A;
    /** The lowest value that is not low. */
    private static final double FAIR = 0.5;
    /** The lowest value that is high. */
    private static final double FINE = 0.7;
    /** The thickness of the edge, in shares of the size of the letters. */
    private static final double EDGE = 0.12;
    /** The thickness of a gauge, in shares of the size of the letters. */
    private static final double THICK = 0.55;

    /** The fonts. */
    private final Fonts fonts;
    /** What it tells. */
    private final StaffCardText text;
    /** The title. */
    private final Label title;
    /** The names of the people. */
    private final Label names;
    /** What they do. */
    private final Label trades;
    /** The names of the gauges. */
    private final Label[] heads;
    /** What they are paid. */
    private final Label pays;
    /** What they do today. */
    private final Label days;
    /** The page. */
    private final Label note;
    /** The left of the trades, of each gauge, of the pays and of the day, from the one of the card, then its width. */
    private final double[] columns;
    /** Whether it is asked. */
    private boolean asked;
    /** Whether it is shown. */
    private boolean shown;
    /** The left. */
    private double x;
    /** The top. */
    private double y;
    /** The height. */
    private double height;
    /** The size of the letters, in pixels. */
    private int letter;

    /**
     * Create the card.
     * 
     * @param textures The textures.
     * @param fonts The fonts.
     * @param strings The texts.
     */
    StaffCard(TextureStore textures, Fonts fonts, StringTable strings)
    {
        super();
        this.fonts = fonts;
        text = new StaffCardText(strings);
        title = new Label(textures, fonts);
        names = new Label(textures, fonts);
        trades = new Label(textures, fonts);
        heads = text.getGaugeNames().stream().map(name -> new Label(textures, fonts)).toArray(Label[]::new);
        pays = new Label(textures, fonts);
        days = new Label(textures, fonts);
        note = new Label(textures, fonts);
        columns = new double[heads.length + 2 + 2];
    }

    /**
     * Ask for the card, or not.
     * 
     * @param wished Whether it is asked.
     */
    void ask(boolean wished)
    {
        asked = wished;
        shown &= wished;
    }

    /**
     * Tell whether the card is asked.
     * 
     * @return <code>true</code> if it is.
     */
    boolean isAsked()
    {
        return asked;
    }

    /**
     * Tell whether the card is shown.
     * 
     * @return <code>true</code> if it is.
     */
    boolean isShown()
    {
        return shown;
    }

    /**
     * Hide the card.
     */
    void hide()
    {
        shown = false;
    }

    /**
     * Show other people.
     * 
     * @param pages The pages to turn, negative for the ones before.
     */
    void turn(int pages)
    {
        text.turn(pages);
    }

    /**
     * Tell whether there are other people to show.
     * 
     * @param pages The pages to turn, negative for the ones before.
     * @return <code>true</code> if there are.
     */
    boolean canTurn(int pages)
    {
        return shown && text.canTurn(pages);
    }

    /**
     * Show the people.
     * 
     * @param season The days.
     * @param size The size of the letters, in pixels.
     */
    void show(Season season, int size)
    {
        text.read(season);
        shown = true;
        title.show(List.of(text.getTitle()), size, Hud.PLATE, WHITE);
        names.show(text.getNames(), size, Hud.PLATE, WHITE);
        trades.show(text.getTrades(), size, Hud.PLATE, NAMES_COLOR);
        final List<String> gauges = text.getGaugeNames();
        for (int i = 0; i < heads.length; i++)
        {
            heads[i].show(List.of(gauges.get(i)), size, Hud.PLATE, NAMES_COLOR);
        }
        pays.showFigures(text.getPays(), size, Hud.PLATE, WHITE);
        days.show(text.getDays(), size, Hud.PLATE, NAMES_COLOR);
        note.show(List.of(text.getNote()), size, Hud.PLATE, NAMES_COLOR);
        if (size != letter)
        {
            letter = size;
            // Its width is the one of the longest texts: it does not move with the page.
            columns[0] = getWidth(text.getWidestNames(season.getStaff()));
            columns[1] = columns[0] + getWidth(text.getWidestTrades()) - size;
            for (int i = 0; i < heads.length; i++)
            {
                columns[i + 2] = columns[i + 1] + getWidth(gauges) - size;
            }
            columns[heads.length + 2] = columns[heads.length + 1] + getWidth(text.getWidestPays());
            columns[heads.length + 2 + 1] = columns[heads.length + 2] + getWidth(text.getWidestDays()) - size;
        }
        height = (double) title.getHeight() + names.getHeight() + note.getHeight();
    }

    /**
     * Get the room of a column.
     * 
     * @param widest The longest texts it can have.
     * @return The width, in pixels.
     */
    private double getWidth(List<String> widest)
    {
        return Caption.getWidth(fonts, widest, letter);
    }

    /**
     * Set the place, once it is shown: under the tools if there is room, else beside them.
     * 
     * @param right The right under the tools, in pixels.
     * @param top The top under the tools, in pixels.
     * @param tools The right beside the tools, in pixels.
     * @param bottom The bottom of the frame, in pixels.
     */
    void setPlace(double right, double top, double tools, double bottom)
    {
        final boolean under = top + height <= bottom;
        x = Math.floor((under ? right : tools) - getWidth());
        y = Math.floor(under ? top : Math.max(0, bottom - height));
    }

    /**
     * Get the left of the card.
     * 
     * @return The column, in pixels.
     */
    double getLeft()
    {
        return x;
    }

    /**
     * Get the width of the card.
     * 
     * @return The width, in pixels.
     */
    double getWidth()
    {
        return columns[columns.length - 1];
    }

    /**
     * Tell whether a point is on the card.
     * 
     * @param pointer The column, in pixels.
     * @param line The line, in pixels.
     * @return <code>true</code> if it is.
     */
    boolean contains(double pointer, double line)
    {
        final boolean across = pointer >= x && pointer < x + getWidth();
        final boolean down = line >= y && line < y + height;
        return shown && across && down;
    }

    /**
     * Draw the card.
     * 
     * @param commands Where to draw.
     * @param shapes The shapes.
     */
    void draw(CommandBuffer commands, Shapes shapes)
    {
        if (shown)
        {
            final double edge = Math.ceil(EDGE * letter);
            final double width = getWidth();
            shapes.color(WHITE)
                  .fillRectangle(commands,
                                 (float) (x - edge),
                                 (float) (y - edge),
                                 (float) (width + 2 * edge),
                                 (float) (height + 2 * edge));
            shapes.color(Hud.PLATE).fillRectangle(commands, (float) x, (float) y, (float) width, (float) height);
            title.draw(commands, (float) x, (float) y);
            final double top = y + title.getHeight();
            names.draw(commands, (float) x, (float) top);
            trades.draw(commands, (float) (x + columns[0] - letter), (float) top);
            for (int i = 0; i < heads.length; i++)
            {
                heads[i].draw(commands, (float) (x + columns[i + 1]), (float) top);
            }
            pays.draw(commands, (float) (x + columns[heads.length + 2] - pays.getWidth()), (float) top);
            days.draw(commands, (float) (x + columns[heads.length + 2] - letter), (float) top);
            drawGauges(commands, shapes, top);
            note.draw(commands, (float) x, (float) (top + names.getHeight()));
        }
    }

    /**
     * Draw the gauges of each line.
     * 
     * @param commands Where to draw.
     * @param shapes The shapes.
     * @param top The top of the lines, in pixels.
     */
    private void drawGauges(CommandBuffer commands, Shapes shapes, double top)
    {
        final double thick = Math.ceil(THICK * letter);
        for (int line = 0; line < text.getGauges().size(); line++)
        {
            final double[] values = text.getGauges().get(line);
            final float place = (float) Math.floor(top + Caption.getMiddle(line + 1, letter) - thick / 2);
            for (int i = 0; i < values.length; i++)
            {
                final float left = (float) (x + columns[i + 1] + letter);
                final double room = columns[i + 2] - columns[i + 1] - letter;
                shapes.color(EMPTY).fillRectangle(commands, left, place, (float) room, (float) thick);
                shapes.color(getColor(values[i]))
                      .fillRectangle(commands, left, place, (float) (room * values[i]), (float) thick);
            }
        }
    }

    /**
     * Get the color of a value.
     * 
     * @param value The value, from 0 to 1.
     * @return The color.
     */
    private static int getColor(double value)
    {
        if (value < FAIR)
        {
            return LOW;
        }
        return value < FINE ? MIDDLING : HIGH;
    }

    /**
     * Release the textures.
     */
    void close()
    {
        for (final Label head : heads)
        {
            head.close();
        }
        title.close();
        names.close();
        trades.close();
        pays.close();
        days.close();
        note.close();
    }
}
