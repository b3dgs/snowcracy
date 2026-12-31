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

/**
 * What the panel and its buttons are about when nothing is drawn nor selected.
 */
public enum Page
{
    /** The resort. */
    RESORT,
    /** What the game does by itself. */
    RULES,
    /** The price of the lifts and the loans. */
    MONEY,
    /** The people who work there. */
    STAFF,
    /** The road, the car parks and the shuttles. */
    ACCESS,
    /** The stamps of what is achieved. */
    STAMPS,
    /** The badges of the ski school. */
    SCHOOL,
    /** The volumes. */
    SOUND,
    /** A neighbor for sale. */
    SALE;

    /**
     * Get the page with a card that a button opens.
     * 
     * @param command The command of the button, <code>null</code> for none.
     * @return The page, <code>null</code> for none.
     */
    static Page of(Command command)
    {
        if (command == null)
        {
            return null;
        }
        return switch (command)
        {
            case BUDGET -> MONEY;
            case STAFF -> STAFF;
            case ACCESS -> ACCESS;
            case STAMPS -> STAMPS;
            case SCHOOL -> SCHOOL;
            default -> null;
        };
    }
}
