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
package com.b3dgs.snowcracy.scene;

import com.b3dgs.snowcracy.hud.Command;
import com.b3dgs.snowcracy.hud.Hud;
import com.b3dgs.snowcracy.hud.Page;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.viewer.MapCamera;

/**
 * The pages that the buttons open over the map, each one in the place of the others.
 */
final class Pages
{
    /**
     * Show or hide the page of a button.
     * 
     * @param command The command of the button.
     * @param hud The buttons and the panel.
     * @param crowd The figures of the visitors.
     */
    static void toggle(Command command, Hud hud, CrowdLayer crowd)
    {
        if (command == Command.VISITORS)
        {
            crowd.toggle();
            hud.askCard(null);
        }
        else
        {
            final boolean hidden = crowd.hide();
            switch (command)
            {
                case BUDGET -> ask(command, Page.MONEY, hidden, hud);
                case STAFF -> ask(command, Page.STAFF, hidden, hud);
                case ACCESS -> ask(command, Page.ACCESS, hidden, hud);
                case STAMPS -> ask(command, Page.STAMPS, hidden, hud);
                case SCHOOL -> ask(command, Page.SCHOOL, hidden, hud);
                case RULES -> hud.askRules(!hud.isAsked(Page.RULES));
                default -> hud.askSound(!hud.isAsked(Page.SOUND));
            }
        }
    }

    /**
     * Ask for the card of a page, or no longer.
     * 
     * @param command The command of its button.
     * @param page The page.
     * @param hidden Whether another card hid it.
     * @param hud The interface.
     */
    private static void ask(Command command, Page page, boolean hidden, Hud hud)
    {
        hud.askCard(hidden || !hud.isAsked(page) ? command : null);
    }

    /**
     * Tell whether the page of the road is open.
     * 
     * @param hud The interface.
     * @return <code>true</code> if it is.
     */
    static boolean isRoad(Hud hud)
    {
        return hud.isAsked(Page.ACCESS);
    }

    /**
     * Click on the map: the sign of a car park opens the page of the road, and a skier is followed.
     * 
     * @param hand The pointer.
     * @param camera Where the map is.
     * @param hud The interface.
     * @param crowd The skiers and the cars.
     * @return <code>true</code> if something was there.
     */
    static boolean click(MapHand hand, MapCamera camera, Hud hud, CrowdLayer crowd)
    {
        final boolean sign = crowd.isSign(hand.getX(), hand.getY(), camera);
        if (sign && !hud.isAsked(Page.ACCESS))
        {
            toggle(Command.ACCESS, hud, crowd);
        }
        return sign || crowd.click(hand.getX(), hand.getY(), camera);
    }

    /**
     * Close the pages and the cards that are open over the map, unless the player draws there.
     * 
     * @param planning What the player is doing.
     * @param hud The interface.
     * @param crowd The figures of the visitors.
     * @return <code>true</code> if something was open.
     */
    static boolean close(Planning planning, Hud hud, CrowdLayer crowd)
    {
        final boolean open = isOpen(planning, hud, crowd);
        if (open)
        {
            hud.closePopup();
            crowd.hide();
        }
        return open;
    }

    /**
     * Click beside what is open over the map to close it. A click on it, or between its buttons, closes nothing.
     * 
     * @param planning What the player is doing.
     * @param hud The interface.
     * @param crowd The figures of the visitors.
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return <code>true</code> if something was open: the map must not take the click.
     */
    static boolean close(Planning planning, Hud hud, CrowdLayer crowd, double x, double y)
    {
        final boolean open = isOpen(planning, hud, crowd);
        return open && (hud.isOnPopup(x, y) || close(planning, hud, crowd));
    }

    /**
     * Tell whether something is open over the map, and the player draws nothing there.
     * 
     * @param planning What the player is doing.
     * @param hud The interface.
     * @param crowd The figures of the visitors.
     * @return <code>true</code> if something is.
     */
    private static boolean isOpen(Planning planning, Hud hud, CrowdLayer crowd)
    {
        // What is selected takes the place of a page, unless its card is still there.
        final boolean seen = planning.getSelection() == null || hud.hasCard();
        return planning.getTool() == Tool.SELECT && seen && (hud.hasPopup() || crowd.isAsked());
    }

    /**
     * Private constructor.
     */
    private Pages()
    {
        super();
    }
}
