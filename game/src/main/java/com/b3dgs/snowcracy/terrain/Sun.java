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

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * The direction of the sun, a vector of length 1.
 * 
 * @param x Its part to the right of the viewer.
 * @param y Its part away from the viewer.
 * @param z Its part up.
 */
public record Sun(double x, double y, double z)
{
    /** Height of the sun, in degrees. */
    private static final double HEIGHT = 36;
    /** Height of the sun over a face that looks at the north, in degrees. */
    private static final double HEIGHT_NORTH = 27;
    /** Turn from the south which makes the light rake the relief, in degrees. */
    private static final double TURN = 38;
    /** Turn from the south over a face that looks at the south, in degrees. */
    private static final double TURN_SOUTH = 52;
    /** Turn from the south over a face that looks at the north, in degrees. */
    private static final double TURN_NORTH = 48;

    /**
     * Create the sun of an area: in the south, turned to one side.
     * 
     * @param exposure The direction the main face looks at.
     * @param side The side it turns to, 1 or -1, when both are lit the same way.
     * @return The sun.
     */
    static Sun of(Exposure exposure, int side)
    {
        final double turn = Math.toRadians(switch (exposure)
        {
            case SOUTH -> TURN_SOUTH * side;
            case NORTH -> TURN_NORTH * side;
            case EAST -> TURN;
            case WEST -> -TURN;
        });
        final int northX = exposure.getNorthX();
        final int northY = exposure.getNorthY();
        final double height = Math.toRadians(exposure == Exposure.NORTH ? HEIGHT_NORTH : HEIGHT);
        return new Sun((-northX * Maths.cos(turn) + northY * Maths.sin(turn)) * Maths.cos(height),
                       (-northX * Maths.sin(turn) - northY * Maths.cos(turn)) * Maths.cos(height),
                       Maths.sin(height));
    }

    /**
     * Get the length of its part along the ground.
     * 
     * @return The length, over 0.
     */
    public double getGroundLength()
    {
        return Maths.length(x, y);
    }

    /**
     * Get the side the light comes from.
     * 
     * @return 1 from the right, -1 from the left.
     */
    public int getSide()
    {
        return x >= 0 ? 1 : -1;
    }

    /**
     * Get the light a slope receives.
     * 
     * @param slopeX The slope of the ground to the right.
     * @param slopeY The slope of the ground away from the viewer.
     * @return The light, 1 when the ground faces the sun, 0 or less when it turns away.
     */
    public double getLight(double slopeX, double slopeY)
    {
        return (-slopeX * x - slopeY * y + z) / Math.sqrt(1 + slopeX * slopeX + slopeY * slopeY);
    }
}
