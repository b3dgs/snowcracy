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

import java.util.List;

/**
 * Snow cannons the player is drawing.
 * 
 * @param line The cannons.
 * @param problem Why they cannot be planned, {@link Problem#NONE} if they can.
 */
public record CannonDraft(CannonLine line, Problem problem)
{
    /**
     * Look for other cannons in the way.
     * 
     * @param line The cannons.
     * @param others The other ones.
     * @return The cannons, and why they cannot be planned.
     */
    static CannonDraft of(CannonLine line, List<CannonLine> others)
    {
        return new CannonDraft(line, others.stream().anyMatch(line::isOver) ? Problem.TAKEN : Problem.NONE);
    }

    /**
     * Get the same draft, refused as it is on a ski route.
     * 
     * @return The draft.
     */
    CannonDraft refuseRoute()
    {
        return new CannonDraft(line, Problem.ROUTE);
    }

    /**
     * Get the same draft, refused for lack of money.
     * 
     * @return The draft.
     */
    CannonDraft refuseMoney()
    {
        return new CannonDraft(line, Problem.MONEY);
    }
}
