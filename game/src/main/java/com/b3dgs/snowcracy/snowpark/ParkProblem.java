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
package com.b3dgs.snowcracy.snowpark;

/**
 * Why the park, or something in it, cannot be placed.
 */
public enum ParkProblem
{
    /** It can. */
    NONE(""),
    /** The park is not on a run. */
    NO_RUN("park.problem_run"),
    /** The run is too short. */
    SHORT("park.problem_short"),
    /** The slope is too gentle to jump. */
    FLAT("park.problem_flat"),
    /** The slope is too steep to land. */
    STEEP("park.problem_steep"),
    /** The feature is out of the park. */
    OUTSIDE("park.problem_outside"),
    /** Another feature is there. */
    OCCUPIED("park.problem_occupied"),
    /** There is no room to come straight on a feature. */
    RUN_IN("park.problem_run_in"),
    /** There is not enough money. */
    MONEY("problem.money");

    /** The key of its text. */
    private final String key;

    /**
     * Create the problem.
     * 
     * @param key The key of its text.
     */
    ParkProblem(String key)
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
