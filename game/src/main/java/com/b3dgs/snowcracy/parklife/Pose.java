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
package com.b3dgs.snowcracy.parklife;

/**
 * The pictures of a rider, in the order of their columns in the file.
 */
final class Pose
{
    /** Riding low. */
    static final int RIDE = 0;
    /** Turning to the far side. */
    static final int FAR = 1;
    /** Turning to the near side. */
    static final int NEAR = 2;
    /** Crouched before a jump. */
    static final int CROUCH = 3;
    /** The first one in the air, then the body turns to the far side. */
    static final int AIR = 4;
    /** The pictures of a whole turn in the air. */
    static final int TURN = 8;
    /** The first one on a rail. */
    static final int SLIDE = 12;
    /** Landing. */
    static final int LANDING = 14;
    /** Going up the far wall of a halfpipe. */
    static final int FAR_WALL = 15;
    /** Going up its near wall. */
    static final int NEAR_WALL = 16;
    /** Fallen. */
    static final int FALLEN = 17;
    /** Waiting. */
    static final int WAITING = 18;
    /** The arms raised. */
    static final int JOY = 19;

    /**
     * Get the picture of a turn in the air.
     * 
     * @param turns The turns done, less than 0 to the near side.
     * @return The column.
     */
    static int getAir(double turns)
    {
        return AIR + Math.floorMod((int) Math.rint(turns * TURN), TURN);
    }

    /**
     * Private constructor.
     */
    private Pose()
    {
        throw new UnsupportedOperationException();
    }
}
