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
package com.b3dgs.snowcracy.guide;

import java.util.Locale;

/**
 * What a new player is told to do next, in the order of the first minutes.
 */
public enum Advice
{
    /** Take the tool of the lifts. */
    LIFT,
    /** Click the town, where the first lift starts. */
    LIFT_START,
    /** Click where the lift ends. */
    LIFT_END,
    /** Click the end again to plan the lift. */
    LIFT_PLAN,
    /** Take the tool of the runs. */
    RUN,
    /** Click the top of the lift, where the run starts. */
    RUN_START,
    /** Click the town, where the run ends. */
    RUN_END,
    /** Let the time run until all is built. */
    TIME,
    /** Let the time run once all is built. */
    WINTER,
    /** Wait for the snow, which the board tells. */
    SNOW,
    /** Look at the first visitors. */
    SKIERS,
    /** Look at the town. */
    TOWN,
    /** Nothing more: the player knows the way. */
    END;

    /** The key of its text. */
    private final String key = "guide." + name().toLowerCase(Locale.ENGLISH);

    /**
     * Get the key of its text.
     * 
     * @return The key in the strings files.
     */
    public String getKey()
    {
        return key;
    }

    /**
     * Tell whether it shows a place of the mountain, rather than a button.
     * 
     * @return <code>true</code> if it does.
     */
    public boolean isOnMap()
    {
        return switch (this)
        {
            case LIFT_START, LIFT_END, LIFT_PLAN, RUN_START, RUN_END -> true;
            default -> false;
        };
    }

    /**
     * Tell whether it is about the first lift.
     * 
     * @return <code>true</code> if it is.
     */
    boolean isOfLift()
    {
        return this == LIFT || this == LIFT_START || this == LIFT_END || this == LIFT_PLAN;
    }

    /**
     * Tell whether it is about the first run.
     * 
     * @return <code>true</code> if it is.
     */
    boolean isOfRun()
    {
        return this == RUN || this == RUN_START || this == RUN_END;
    }
}
