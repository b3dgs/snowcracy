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
 * How a lift carries the skiers, which tells what may be in the middle of its line.
 */
public enum LiftFamily
{
    // CHECKSTYLE OFF: MagicNumber (the angles of each family, in degrees)

    /** Carries them standing on a belt laid on the ground, always in a straight line. */
    CARPET(1, 0, false),
    /** Pulls them on the snow: the line may turn once, around a pulley. */
    SURFACE(30, 90, false),
    /** Carries them on chairs: there may be a mid station, almost in line with the others. */
    CHAIR(0, 30, true),
    /** Carries them in cabins, up and down, with a mid station as on chairs. */
    CABIN(0, 30, true);

    /** The smallest turn in the middle, in degrees. */
    private final double minTurn;
    /** The largest turn in the middle, in degrees. */
    private final double maxTurn;
    /** Whether skiers get on and off in the middle. */
    private final boolean station;

    /**
     * Create the family.
     * 
     * @param minTurn The smallest turn in the middle, in degrees.
     * @param maxTurn The largest turn in the middle, in degrees.
     * @param station Whether skiers get on and off in the middle.
     */
    LiftFamily(double minTurn, double maxTurn, boolean station)
    {
        this.minTurn = minTurn;
        this.maxTurn = maxTurn;
        this.station = station;
    }

    /**
     * Tell whether skiers get on and off in the middle.
     * 
     * @return <code>true</code> for a mid station, <code>false</code> for a turn.
     */
    public boolean hasMidStation()
    {
        return station;
    }

    /**
     * Tell whether the line may have something in its middle, a turn or a mid station.
     * 
     * @return <code>true</code> if it may.
     */
    public boolean hasMiddle()
    {
        return minTurn <= maxTurn;
    }

    /**
     * Tell whether it stays on the ground all the way.
     * 
     * @return <code>true</code> if it does, <code>false</code> under a cable in the air.
     */
    boolean isOnGround()
    {
        return this == CARPET || this == SURFACE;
    }

    /**
     * Tell whether the line may turn by an angle in the middle.
     * 
     * @param degrees The angle, in degrees, 0 for a straight line.
     * @return <code>true</code> if it may.
     */
    boolean isTurn(double degrees)
    {
        return degrees >= minTurn && degrees <= maxTurn;
    }
}
