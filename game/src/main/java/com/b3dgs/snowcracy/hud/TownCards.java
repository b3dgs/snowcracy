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
import com.b3dgs.snowcracy.town.TownPlanning;

/**
 * The cards of the town, one at a time: the town, unless the budget or the ski school is asked.
 */
final class TownCards
{
    /** The card of the town. */
    private final TownCard town;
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
     */
    TownCards(Resources resources, TextureStore textures, Fonts fonts, StringTable strings)
    {
        super();
        town = new TownCard(textures, fonts, strings);
        budget = new BudgetCard(textures, fonts, strings);
        school = new SchoolCard(resources, textures, fonts, strings);
    }

    /**
     * Show the card of a tool, or the one of the town again.
     * 
     * @param command The tool: the budget or the ski school.
     */
    void toggle(Command command)
    {
        budget.ask(command == Command.BUDGET && !budget.isAsked());
        school.ask(command == Command.SCHOOL && !school.isAsked());
    }

    /**
     * Tell whether the card of the town is the one shown.
     * 
     * @return <code>true</code> if no other is asked.
     */
    private boolean isTown()
    {
        return !budget.isAsked() && !school.isAsked();
    }

    /**
     * Show the card asked.
     * 
     * @param planning What the player does in the town.
     * @param season The days.
     * @param resort The resort.
     * @param size The size of the letters, in pixels.
     */
    void show(TownPlanning planning, Season season, Resort resort, int size)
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
            town.show(planning, season, size);
        }
    }

    /**
     * Set the place, once shown: under the tools if there is room, else beside them.
     * 
     * @param right The right under the tools, in pixels.
     * @param top The top under the tools, in pixels.
     * @param tools The right beside the tools, in pixels.
     * @param bottom The bottom of the frame, in pixels.
     */
    void setPlace(double right, double top, double tools, double bottom)
    {
        if (isTown())
        {
            town.setPlace(right, top, tools, bottom);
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
        return isTown() ? town.contains(x, y) : budget.contains(x, y) || school.contains(x, y);
    }

    /**
     * Draw the card shown.
     * 
     * @param commands Where to draw.
     * @param shapes The shapes.
     */
    void draw(CommandBuffer commands, Shapes shapes)
    {
        budget.draw(commands, shapes);
        school.draw(commands, shapes);
        if (isTown())
        {
            town.draw(commands, shapes);
        }
    }

    /**
     * Release the textures.
     */
    void close()
    {
        town.close();
        budget.close();
        school.close();
    }
}
