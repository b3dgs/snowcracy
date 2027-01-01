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
package com.b3dgs.snowcracy.construction;

/**
 * How far a work is.
 * 
 * @param done The days of work done, 0 when it is only planned.
 * @param days The days of work it needs.
 */
public record Progress(int done, int days)
{
    /**
     * Get the part that is done.
     * 
     * @return From 0 to 1.
     */
    public double getShare()
    {
        return Math.min(1, (double) done / days);
    }

    /**
     * Get the days of work left.
     * 
     * @return The days, at least one: what is finished is not a work any more.
     */
    public int getLeft()
    {
        return Math.max(1, days - done);
    }

    /**
     * Tell whether the works are started.
     * 
     * @return <code>false</code> if it is only planned.
     */
    public boolean isStarted()
    {
        return done > 0;
    }
}
