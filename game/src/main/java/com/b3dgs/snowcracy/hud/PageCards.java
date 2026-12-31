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
 * The cards beside the buttons of a page, one at a time: the budget, the staff, the road, the stamps, the ski school.
 */
final class PageCards
{
    /** The card of the budget. */
    private final BudgetCard budget;
    /** The card of the staff. */
    private final StaffCard staff;
    /** The card of the road. */
    private final RoadCard road;
    /** The booklet of stamps. */
    private final StampCard stamps;
    /** The board of the ski school. */
    private final SchoolCard school;
    /** The days whose end was shown, <code>null</code> before a game is lost. */
    private Season ended;

    /**
     * Create the cards.
     * 
     * @param resources The game resources.
     * @param textures The textures.
     * @param fonts The fonts.
     * @param strings The texts.
     */
    PageCards(Resources resources, TextureStore textures, Fonts fonts, StringTable strings)
    {
        super();
        budget = new BudgetCard(textures, fonts, strings);
        staff = new StaffCard(textures, fonts, strings);
        road = new RoadCard(resources, textures, fonts, strings);
        stamps = new StampCard(resources, textures, fonts, strings);
        school = new SchoolCard(resources, textures, fonts, strings);
    }

    /**
     * Ask for the card of a page.
     * 
     * @param page The page, <code>null</code> for no card.
     */
    void ask(Page page)
    {
        budget.ask(page == Page.MONEY);
        staff.ask(page == Page.STAFF);
        road.ask(page == Page.ACCESS);
        stamps.ask(page == Page.STAMPS);
        school.ask(page == Page.SCHOOL);
    }

    /**
     * Tell whether the game was just lost: the booklet then opens by itself, once.
     * 
     * @param season The days.
     * @return <code>true</code> the first time for these days.
     */
    boolean isEnding(Season season)
    {
        final boolean ending = season.getBudget().isLost() && season != ended;
        if (ending)
        {
            ended = season;
        }
        return ending;
    }

    /**
     * Get the page whose card is asked.
     * 
     * @return The page, <code>null</code> for none.
     */
    Page getAsked()
    {
        final Page last = road.isAsked() ? Page.ACCESS : getBadges();
        final Page other = staff.isAsked() ? Page.STAFF : last;
        return budget.isAsked() ? Page.MONEY : other;
    }

    /**
     * Get the page of the stamps or of the ski school if it is asked.
     * 
     * @return The page, <code>null</code> if none of them is.
     */
    private Page getBadges()
    {
        final Page last = school.isAsked() ? Page.SCHOOL : null;
        return stamps.isAsked() ? Page.STAMPS : last;
    }

    /**
     * Tell whether a card is shown.
     * 
     * @return <code>true</code> if there is one.
     */
    boolean isShown()
    {
        final boolean badges = stamps.isShown() || school.isShown();
        return budget.isShown() || staff.isShown() || road.isShown() || badges;
    }

    /**
     * Hide the cards.
     */
    void hide()
    {
        budget.hide();
        staff.hide();
        road.hide();
        stamps.hide();
        school.hide();
    }

    /**
     * Show the card asked, if any.
     * 
     * @param season The days.
     * @param plan What is planned.
     * @param size The size of the letters, in pixels.
     */
    void show(Season season, Resort plan, int size)
    {
        hide();
        if (budget.isAsked())
        {
            budget.show(season, plan, size);
        }
        else if (staff.isAsked())
        {
            staff.show(season, size);
        }
        else if (road.isAsked())
        {
            road.show(season, size);
        }
        else if (stamps.isAsked())
        {
            stamps.show(season, size);
        }
        else if (school.isAsked())
        {
            school.show(season, size);
        }
    }

    /**
     * Set the place, once shown: under the tools if there is room, else beside them.
     * 
     * @param right The right under the tools, in pixels.
     * @param top The top under the tools, in pixels.
     * @param tools The right beside the tools, in pixels.
     * @param bottom The bottom of the frame, in pixels.
     * @param panel The right of the panel, in pixels.
     */
    void setPlace(double right, double top, double tools, double bottom, double panel)
    {
        budget.setPlace(right, top, tools, bottom);
        staff.setPlace(right, top, tools, bottom);
        road.setPlace(panel, tools, bottom);
        stamps.setPlace(right, top, tools, bottom);
        school.setPlace(right, top, tools, bottom);
    }

    /**
     * Get the left of the card shown.
     * 
     * @return The column, in pixels.
     */
    double getLeft()
    {
        final double first = school.isShown() ? school.getLeft() : budget.getLeft();
        final double last = stamps.isShown() ? stamps.getLeft() : first;
        final double other = road.isShown() ? road.getLeft() : last;
        return staff.isShown() ? staff.getLeft() : other;
    }

    /**
     * Show other people on the card of the staff.
     * 
     * @param count The pages to turn, negative for the ones before.
     */
    void turn(int count)
    {
        staff.turn(count);
    }

    /**
     * Tell whether there are other people to show.
     * 
     * @param count The pages to turn, negative for the ones before.
     * @return <code>true</code> if there are.
     */
    boolean canTurn(int count)
    {
        return staff.canTurn(count);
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
        final boolean onBadges = stamps.contains(x, y) || school.contains(x, y);
        return budget.contains(x, y) || staff.contains(x, y) || road.contains(x, y) || onBadges;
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
        staff.draw(commands, shapes);
        road.draw(commands, shapes);
        stamps.draw(commands, shapes);
        school.draw(commands, shapes);
    }

    /**
     * Release the textures.
     */
    void close()
    {
        budget.close();
        staff.close();
        road.close();
        stamps.close();
        school.close();
    }
}
