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
 * A lift the player is drawing.
 * 
 * @param from The bottom station.
 * @param middle The turn or the mid station, <code>null</code> for a straight line.
 * @param to The top station.
 * @param type Its type, the one asked or the one that suits it.
 * @param length The length of its cable, in meters.
 * @param rise The rise, in meters.
 * @param problem Why it cannot be planned, {@link Problem#NONE} if it can.
 */
public record LiftDraft(Station from,
                        Station middle,
                        Station to,
                        LiftType type,
                        double length,
                        double rise,
                        Problem problem)
{
    /**
     * Get the line of the lift.
     * 
     * @return Its points, from the bottom to the top.
     */
    public List<GroundPoint> getLine()
    {
        return middle == null ? List.of(from.getPoint(), to.getPoint())
                              : List.of(from.getPoint(), middle.getPoint(), to.getPoint());
    }

    /**
     * Get how much the lift turns in the middle.
     * 
     * @return The angle, in degrees, 0 for a straight line.
     */
    public double getTurn()
    {
        return LiftLine.getTurn(getLine());
    }

    /**
     * Get the same draft, refused for lack of money.
     * 
     * @return The draft.
     */
    LiftDraft refuseMoney()
    {
        return new LiftDraft(from, middle, to, type, length, rise, Problem.MONEY);
    }
}
