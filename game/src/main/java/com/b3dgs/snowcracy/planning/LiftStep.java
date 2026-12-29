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
package com.b3dgs.snowcracy.planning;

/**
 * What the next click does for the lift being drawn.
 */
public enum LiftStep
{
    /** It places the first end. */
    START("hint.lift_first"),
    /** It places the other end. */
    END("hint.lift_second"),
    /** It plans the lift, on its last point. */
    CONFIRM("hint.lift_confirm"),
    /** It goes on: the last point becomes a turn. */
    TURN("hint.lift_turn"),
    /** It goes on: the last point becomes a mid station. */
    STATION("hint.lift_station"),
    /** It moves the last point: the lift cannot turn there, or turns already. */
    MOVE("hint.lift_move");

    /** The key of its text. */
    private final String key;

    /**
     * Create the step.
     * 
     * @param key The key of its text.
     */
    LiftStep(String key)
    {
        this.key = key;
    }

    /**
     * Get the key of its text.
     * 
     * @return The key in the strings files.
     */
    public String getKey()
    {
        return key;
    }
}
