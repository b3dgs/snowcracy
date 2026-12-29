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
 * The end of a run: a station, or another run it leaves or meets on its way. It has neither once the player removed
 * what was there.
 * 
 * @param station The index of the station, {@link #NONE} elsewhere.
 * @param run The index of the other run, {@link #NONE} elsewhere.
 */
public record RunEnd(int station, int run)
{
    /** No station, or no run. */
    public static final int NONE = -1;
    /** An end linked to nothing. */
    static final RunEnd LOOSE = new RunEnd(NONE, NONE);

    /**
     * Tell whether the end is at a station.
     * 
     * @return <code>true</code> if it is.
     */
    public boolean isStation()
    {
        return station != NONE;
    }

    /**
     * Tell whether the end is on another run.
     * 
     * @return <code>true</code> if it is.
     */
    public boolean isRun()
    {
        return run != NONE;
    }
}
