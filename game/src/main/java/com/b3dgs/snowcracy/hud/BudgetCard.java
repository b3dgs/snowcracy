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
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.Season;

/**
 * The card of the budget: the money, and the accounts of two seasons side by side. Its size has room for the largest
 * amounts and does not change with them.
 */
final class BudgetCard
{
    /** The color of the letters. */
    private static final int WHITE = 0xFFFFFFFF;
    /** The color of the names of the figures. */
    private static final int NAMES_COLOR = 0xFFB9C8E6;
    /** The width of the edge, in letters. */
    private static final double EDGE = 0.12;
    /** The place of the sign of the currency before the money, in letters. */
    private static final double SIGN = 0.25;
    /** The middle of the first line of a text, in letters. */
    private static final double FIRST = 1.25;

    /** The fonts. */
    private final Fonts fonts;
    /** The texts. */
    private final BudgetText text;
    /** The title. */
    private final Label title;
    /** The names of the figures of today. */
    private final Label todayNames;
    /** The figures of today. */
    private final Label today;
    /** The names of the accounts. */
    private final Label names;
    /** The accounts of this season. */
    private final Label current;
    /** The accounts of the season before. */
    private final Label last;
    /** The sentence under them. */
    private final Label note;
    /** Whether it is asked. */
    private boolean asked;
    /** Whether it is shown. */
    private boolean shown;
    /** The first column, in pixels. */
    private double x;
    /** The first line, in pixels. */
    private double y;
    /** The width, in pixels. */
    private double width;
    /** The width of a column of figures, in pixels. */
    private double column;
    /** The height, in pixels. */
    private double height;
    /** The size of the letters, in pixels. */
    private int letter;
    /** Whether the display is too small for the lines where nothing came or went. */
    private boolean tight;

    /**
     * Create the card.
     * 
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param strings The texts.
     */
    BudgetCard(TextureStore textures, Fonts fonts, StringTable strings)
    {
        super();
        this.fonts = fonts;
        text = new BudgetText(strings);
        title = new Label(textures, fonts);
        todayNames = new Label(textures, fonts);
        today = new Label(textures, fonts);
        names = new Label(textures, fonts);
        current = new Label(textures, fonts);
        last = new Label(textures, fonts);
        note = new Label(textures, fonts);
    }

    /**
     * Ask for it, or no longer.
     * 
     * @param wished Whether it is asked.
     */
    void ask(boolean wished)
    {
        asked = wished;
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
     * Tell whether it is asked: it can still be hidden by another card.
     * 
     * @return <code>true</code> if it is.
     */
    boolean isAsked()
    {
        return asked;
    }

    /**
     * Show nothing.
     */
    void hide()
    {
        shown = false;
    }

    /**
     * Show the money.
     * 
     * @param season The days.
     * @param plan What is planned.
     * @param size The size of the letters, in pixels.
     */
    void show(Season season, Resort plan, int size)
    {
        text.read(season, plan);
        shown = true;
        title.show(List.of(text.getTitle()), size, Hud.PLATE, WHITE);
        todayNames.show(text.getTodayNames(), size, Hud.PLATE, NAMES_COLOR);
        today.showFigures(text.getToday(), size, Hud.PLATE, season.getBudget().getCash() < 0 ? Hud.DEBT : WHITE);
        showAccounts(size);
        note.show(List.of(text.getNote()), size, Hud.PLATE, WHITE);
        if (size != letter)
        {
            letter = size;
            column = Caption.getWidth(fonts, text.getWidestFigures(), size);
            width = Math.max(Caption.getWidth(fonts, text.getSentences(), size),
                             Math.max((double) todayNames.getWidth() + size, names.getWidth() + column) + column);
        }
        height = getAround() + names.getHeight();
    }

    /**
     * Show the accounts.
     * 
     * @param size The size of the letters, in pixels.
     */
    private void showAccounts(int size)
    {
        names.show(getLines(text.getNames()), size, Hud.PLATE, NAMES_COLOR);
        current.showFigures(getLines(text.getCurrent()), size, Hud.PLATE, WHITE);
        last.showFigures(getLines(text.getLast()), size, Hud.PLATE, NAMES_COLOR);
    }

    /**
     * Get the lines of a column there is room for.
     * 
     * @param lines All its lines.
     * @return Those that are shown.
     */
    private List<String> getLines(List<String> lines)
    {
        return tight ? text.getUsed(lines) : lines;
    }

    /**
     * Get the height of what is around the accounts.
     * 
     * @return The height, in pixels.
     */
    private double getAround()
    {
        return (double) title.getHeight() + todayNames.getHeight() + note.getHeight();
    }

    /**
     * Set the place.
     * 
     * @param right The column after the last one, in pixels.
     * @param top The first line, in pixels.
     * @param tools The column after the last one when it stands beside the tools, in pixels.
     * @param bottom The height of the display, in pixels.
     */
    void setPlace(double right, double top, double tools, double bottom)
    {
        final int lines = text.getNames().size();
        final double all = (double) names.getHeight() * lines / getLines(text.getNames()).size();
        final boolean small = getAround() + all > bottom;
        if (small != tight)
        {
            tight = small;
            showAccounts(letter);
            height = getAround() + names.getHeight();
        }
        final boolean under = top + height <= bottom;
        x = Math.floor((under ? right : tools) - width);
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
        final int accounts = names.getWidth() + current.getWidth() + last.getWidth();
        return Math.max(note.getWidth(), Math.max(todayNames.getWidth() + today.getWidth(), accounts));
    }

    /**
     * Tell whether a place is on it.
     * 
     * @param pointer The column, in pixels.
     * @param line The line, in pixels.
     * @return <code>true</code> if it is.
     */
    boolean contains(double pointer, double line)
    {
        final boolean across = pointer >= x && pointer < x + width;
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
            final double right = x + width;
            title.draw(commands, (float) x, (float) y);
            double line = y + title.getHeight();
            todayNames.draw(commands, (float) x, (float) line);
            final double money = right - today.getWidth();
            today.draw(commands, (float) money, (float) line);
            Flake.draw(commands, shapes, money - SIGN * letter, line + FIRST * letter, letter);
            line += todayNames.getHeight();
            names.draw(commands, (float) x, (float) line);
            current.draw(commands, (float) (right - column - current.getWidth()), (float) line);
            last.draw(commands, (float) (right - last.getWidth()), (float) line);
            note.draw(commands, (float) x, (float) (line + names.getHeight()));
        }
    }

    /**
     * Release the textures.
     */
    void close()
    {
        title.close();
        todayNames.close();
        today.close();
        names.close();
        current.close();
        last.close();
        note.close();
    }
}
