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
                case BUDGET -> hud.askCard(hidden || !hud.isAsked(Page.MONEY) ? command : null);
                case STAFF -> hud.askCard(hidden || !hud.isAsked(Page.STAFF) ? command : null);
                case RULES -> hud.askRules(!hud.isAsked(Page.RULES));
                default -> hud.askSound(!hud.isAsked(Page.SOUND));
            }
        }
    }

    /**
     * Private constructor.
     */
    private Pages()
    {
        super();
    }
}
