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
 * A run the player is drawing.
 * 
 * @param grade Its level: the one asked, or the one its steepness suggests. <code>null</code> without a path.
 * @param path Its line, from top to bottom, <code>null</code> when it has a problem.
 * @param profile Its measures, <code>null</code> when it has a problem.
 * @param problem Why it cannot be planned, {@link Problem#NONE} if it can.
 */
public record RunDraft(Grade grade, Path path, RunProfile profile, Problem problem)
{
    /**
     * Create a run that cannot be planned.
     * 
     * @param problem The reason.
     * @return The draft.
     */
    static RunDraft refuse(Problem problem)
    {
        return new RunDraft(null, null, null, problem);
    }

    /**
     * Get the same draft, refused for lack of money.
     * 
     * @return The draft.
     */
    RunDraft refuseMoney()
    {
        return new RunDraft(grade, path, profile, Problem.MONEY);
    }
}
