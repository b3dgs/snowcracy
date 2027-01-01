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
 * Creates the lines of runs for the tests of the other packages.
 */
public final class TestPath
{
    /**
     * Create a straight line to the left.
     * 
     * @param right The column where it starts, in meters.
     * @param left The column where it ends, in meters.
     * @return The line, of three points.
     */
    public static Path create(double right, double left)
    {
        return new Path(new double[]
        {
            right, (right + left) / 2, left
        }, new double[3]);
    }

    /**
     * Private constructor.
     */
    private TestPath()
    {
        throw new AssertionError();
    }
}
