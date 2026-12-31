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
package com.b3dgs.snowcracy.road;

import java.util.Locale;

/**
 * Why a car park cannot be made larger or smaller.
 */
public enum ParkProblem
{
    /** It can. */
    NONE,
    /** No road goes there. */
    NO_ROAD,
    /** There is nothing left to remove. */
    EMPTY,
    /** There is no more ground. */
    FULL,
    /** What is built is only removed in the works season. */
    BUILT,
    /** There is not enough money. */
    MONEY;

    /**
     * Get the key of its text.
     * 
     * @return The key in the strings files.
     */
    public String getKey()
    {
        return "access.problem." + name().toLowerCase(Locale.ENGLISH);
    }
}
