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
package com.b3dgs.snowcracy.resort;

/**
 * Why a lift, a run or snow cannons cannot be planned where the player draws it.
 */
public enum Problem
{
    /** None: it can be planned. */
    NONE(""),
    /** It starts or ends on water, on a cliff or at the edge of the area. */
    GROUND("problem.ground"),
    /** Its ends are too near. */
    SHORT("problem.short"),
    /** Its ends are too far. */
    LONG("problem.long"),
    /** Two stations of the lift are too far: it needs one more on the way. */
    SECTION("problem.section"),
    /** The lift does not go up enough. */
    FLAT("problem.flat"),
    /** The lift is too steep. */
    STEEP("problem.steep"),
    /** The mountain rises above the cable. */
    CABLE("problem.cable"),
    /** The ground is too steep or goes down under a lift that pulls the skiers on the snow. */
    SNOW_WAY("problem.snow_way"),
    /** The lift does not turn enough, or too much, for its type. */
    TURN("problem.turn"),
    /** The lift crosses another one. */
    CROSSING("problem.crossing"),
    /** The run does not go down. */
    UPHILL("problem.uphill"),
    /** The ground has no way down for the run, or none of the level asked. */
    NO_WAY("problem.no_way"),
    /** The ground is too steep for a cross-country ski trail. */
    NO_GENTLE("problem.no_gentle"),
    /** The cross-country ski trail starts too far from a road and from the town. */
    REACH("problem.reach"),
    /** Other snow cannons are already here. */
    TAKEN("problem.taken"),
    /** Ski routes have no snow cannons. */
    ROUTE("problem.route"),
    /** The cable is too long. */
    LONG_CABLE("problem.long_cable"),
    /** No charge would set off an avalanche. */
    NO_SLOPE("problem.no_slope"),
    /** The resort has not enough money. */
    MONEY("problem.money");

    /** The key of its text. */
    private final String key;

    /**
     * Create the problem.
     * 
     * @param key The key of its text.
     */
    Problem(String key)
    {
        this.key = key;
    }

    /**
     * Get the key of its text.
     * 
     * @return The key, empty for {@link #NONE}.
     */
    public String getKey()
    {
        return key;
    }
}
