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
 * Tells which kind of lift suits a line.
 */
final class LiftAdvisor
{
    /** Reads the ground under the line. */
    private final LiftGround ground;

    /**
     * Create the advisor.
     * 
     * @param ground Reads the ground under the line.
     */
    LiftAdvisor(LiftGround ground)
    {
        super();
        this.ground = ground;
    }

    /**
     * Get the type that suits a lift.
     * 
     * @param line Its points, from the bottom to the top.
     * @param length The length of the cable, in meters.
     * @param rise The rise, in meters.
     * @param fromTown Whether it starts in the town.
     * @return The type.
     */
    LiftType suggest(List<GroundPoint> line, double length, double rise, boolean fromTown)
    {
        final LiftType type;
        if (line.size() == 2)
        {
            type = LiftType.of(length, rise, fromTown);
        }
        else
        {
            type = LiftFamily.CHAIR.isTurn(LiftLine.getTurn(line)) ? LiftType.ofStations(length, rise)
                                                                    : LiftType.PLATTER;
        }
        final boolean carried = type.getFamily() != LiftFamily.SURFACE
                                || line.size() > 2
                                || ground.isSnowWay(line, type.getFigures().maxSlope());
        return carried ? type : LiftType.CHAIR_3;
    }
}
