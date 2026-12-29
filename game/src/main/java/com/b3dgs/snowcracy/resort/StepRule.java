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
 * What a way costs from a cell to another one.
 */
interface StepRule
{
    /** The cost of a step that is not allowed. */
    double FORBIDDEN = -1;

    /**
     * Get the most cells tried before a search gives up.
     * 
     * @return The count.
     */
    int getLimit();

    /**
     * Tell whether the way may not pass on a cell.
     * 
     * @param cell The cell.
     * @return <code>true</code> if it may not.
     */
    boolean isBlocked(int cell);

    /**
     * Get the cell a way already built leads to.
     * 
     * @param cell The cell.
     * @return The next cell, {@link RouteFinder#NONE} without such a way.
     */
    int getShortcut(int cell);

    /**
     * Get the cost of a step.
     * 
     * @param cell The cell it leaves.
     * @param move The step.
     * @param next The cell it reaches.
     * @return The cost of a meter, 1 on perfect ground, or {@link #FORBIDDEN}.
     */
    double getCost(int cell, Move move, int next);
}
