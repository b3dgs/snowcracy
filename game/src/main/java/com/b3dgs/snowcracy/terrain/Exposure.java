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
package com.b3dgs.snowcracy.terrain;

/**
 * The direction a slope looks at.
 */
public enum Exposure
{
    /** Shaded, the snow stays. */
    NORTH(0, -1),
    /** In the sun in the morning. */
    EAST(1, 0),
    /** In the sun all day. */
    SOUTH(0, 1),
    /** In the sun in the afternoon. */
    WEST(-1, 0);

    /** Part of the north to the right of the viewer. */
    private final int northX;
    /** Part of the north away from the viewer. */
    private final int northY;

    /**
     * Create the direction.
     * 
     * @param northX Part of the north to the right of the viewer, when the main face looks at this direction.
     * @param northY Part of the north away from the viewer.
     */
    Exposure(int northX, int northY)
    {
        this.northX = northX;
        this.northY = northY;
    }

    /**
     * Get the part of the north to the right of a viewer in front of a face that looks at this direction.
     * 
     * @return The part, from -1 to 1.
     */
    public int getNorthX()
    {
        return northX;
    }

    /**
     * Get the part of the north away from a viewer in front of a face that looks at this direction.
     * 
     * @return The part, from -1 to 1.
     */
    public int getNorthY()
    {
        return northY;
    }

    /**
     * Get the direction the other side of the mountain looks at.
     * 
     * @return The opposite direction.
     */
    public Exposure getOpposite()
    {
        return switch (this)
        {
            case NORTH -> SOUTH;
            case EAST -> WEST;
            case SOUTH -> NORTH;
            case WEST -> EAST;
        };
    }
}
