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
 * The lift, the run or the snow cannons the player selected.
 * 
 * @param kind What it is.
 * @param index Its index in the resort.
 */
public record Selection(Kind kind, int index)
{
    /**
     * Create the selection of a lift or a run.
     * 
     * @param lift Whether it is a lift, else a run.
     * @param index Its index in the resort.
     */
    public Selection(boolean lift, int index)
    {
        this(lift ? Kind.LIFT : Kind.RUN, index);
    }

    /**
     * Tell whether it is a lift.
     * 
     * @return <code>true</code> if it is.
     */
    public boolean lift()
    {
        return kind == Kind.LIFT;
    }

    /**
     * What can be selected.
     */
    public enum Kind
    {
        /** A lift. */
        LIFT,
        /** A run. */
        RUN,
        /** Snow cannons along a run. */
        CANNONS,
        /** A cross-country ski trail. */
        TRAIL,
        /** A blasting line. */
        BLAST
    }
}
