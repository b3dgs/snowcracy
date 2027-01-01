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

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.Season;

/**
 * The cards of the town or of the snowpark, one at a time: the one of the place, unless the budget or the ski school is
 * asked. The one of the place can be hidden.
 */
final class InnerCards
{
    /** The space between the card and the button that hides it, in pixels. */
    private static final double GAP = 4;

    /** The card of the place. */
    private final FigureCard place;
    /** Hides the card of the place. */
    private final Fold fold = new Fold(Command.FOLD_CARD);
    /** The card of the budget. */
    private final BudgetCard budget;
    /** The board of the ski school. */
    private final SchoolCard school;

    /**
     * Create the cards.
     * 
     * @param resources The game resources.
     * @param textures The textures.
     * @param fonts The fonts.
     * @param strings The texts.
     * @param text What the card of the place tells.
     */
    InnerCards(Resources resources, TextureStore textures, Fonts fonts, StringTable strings, FigureText text)
    {
        super();
        place = new FigureCard(textures, fonts, text);
        budget = new BudgetCard(textures, fonts, strings);
        school = new SchoolCard(resources, textures, fonts, strings);
    }

    /**
     * Show the card of a tool, or the one of the place again.
     * 
     * @param command The tool: the budget or the ski school.
     */
    void toggle(Command command)
    {
        budget.ask(command == Command.BUDGET && !budget.isAsked());
        school.ask(command == Command.SCHOOL && !school.isAsked());
    }

    /**
     * Take whether the card of the place is hidden.
     * 
     * @param folded <code>true</code> if it is.
     */
    void setFolded(boolean folded)
    {
        fold.setFolded(folded);
    }

    /**
     * Show the card of the place again.
     */
    void leave()
    {
        budget.ask(false);
        school.ask(false);
    }

    /**
     * Tell whether the budget or the ski school is asked.
     * 
     * @return <code>true</code> if one of them is.
     */
    boolean isAsked()
    {
        return budget.isAsked() || school.isAsked();
    }

    /**
     * Tell whether the card of the place is the one shown.
     * 
     * @return <code>true</code> if no other is asked and it is not hidden.
     */
    private boolean isPlace()
    {
        return !isAsked() && !fold.isFolded();
    }

    /**
     * Find the button that hides the card of the place.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return What it asks, <code>null</code> if it is elsewhere.
     */
    Command find(double x, double y)
    {
        return fold.find(x, y);
    }

    /**
     * Show the card asked.
     * 
     * @param season The days.
     * @param resort The resort.
     * @param size The size of the letters, in pixels.
     */
    void show(Season season, Resort resort, int size)
    {
        budget.hide();
        school.hide();
        if (budget.isAsked())
        {
            budget.show(season, resort, size);
        }
        else if (school.isAsked())
        {
            school.show(season, size);
        }
        else
        {
            place.show(size);
        }
    }

    /**
     * Set the place, once shown: under the tools if there is room, else beside them.
     * 
     * @param right The right under the tools, in pixels.
     * @param top The top under the tools, in pixels.
     * @param tools The right beside the tools, in pixels.
     * @param bottom The bottom of the frame, in pixels.
     * @param side The side of the button that hides the card, in pixels.
     */
    void setPlace(double right, double top, double tools, double bottom, double side)
    {
        fold.setPresent(!isAsked());
        if (isPlace())
        {
            place.setPlace(right, top, tools, bottom);
            fold.setPlace(Math.max(0, place.getLeft() - side - GAP), place.getTop(), side);
        }
        else if (fold.isFolded() && !isAsked())
        {
            final boolean under = top + side <= bottom;
            fold.setPlace((under ? right : tools) - side, under ? top : bottom - side, side);
        }
        else
        {
            budget.setPlace(right, top, tools, bottom);
            school.setPlace(right, top, tools, bottom);
        }
    }

    /**
     * Tell whether a point is on the card shown.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return <code>true</code> if it is.
     */
    boolean contains(double x, double y)
    {
        return isPlace() ? place.contains(x, y) : budget.contains(x, y) || school.contains(x, y);
    }

    /**
     * Draw the card shown.
     * 
     * @param commands Where to draw.
     * @param shapes The shapes.
     * @param hover The light under the pointer.
     */
    void draw(CommandBuffer commands, Shapes shapes, Hover hover)
    {
        budget.draw(commands, shapes);
        school.draw(commands, shapes);
        if (isPlace())
        {
            place.draw(commands, shapes);
        }
        fold.draw(commands, shapes, hover);
    }

    /**
     * Release the textures.
     */
    void close()
    {
        place.close();
        budget.close();
        school.close();
    }
}
