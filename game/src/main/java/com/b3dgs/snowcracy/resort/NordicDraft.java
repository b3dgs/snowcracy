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
 * A cross-country ski trail the player is drawing.
 * 
 * @param path The line found so far, <code>null</code> before there is one.
 * @param length Its length, in meters.
 * @param climb What it goes up, every rise added, in meters.
 * @param closed Whether it is back where it starts, as it must be to be planned.
 * @param problem Why it cannot go there, {@link Problem#NONE} if it can.
 */
public record NordicDraft(Path path, double length, double climb, boolean closed, Problem problem)
{
    /**
     * Tell whether the trail cannot be built as it is drawn.
     * 
     * @return <code>true</code> if the loop is wrong or too expensive.
     */
    public boolean isRefused()
    {
        return closed && problem != Problem.NONE || problem == Problem.MONEY;
    }

    /**
     * Get the same draft, refused for lack of money.
     * 
     * @return The draft.
     */
    NordicDraft refuseMoney()
    {
        return new NordicDraft(path, length, climb, closed, Problem.MONEY);
    }

    /**
     * Get the trail.
     * 
     * @param name Its name.
     * @return The trail.
     */
    NordicTrail create(Text name)
    {
        return new NordicTrail(name, path, length, climb);
    }
}
