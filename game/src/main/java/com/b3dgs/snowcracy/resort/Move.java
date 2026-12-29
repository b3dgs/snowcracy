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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * A straight step from a cell to another one near it.
 * 
 * @param x The columns to the right.
 * @param y The rows to the back.
 * @param length Its length, in meters.
 */
record Move(int x, int y, double length)
{
    /** The most columns or rows of a step. */
    private static final int REACH = 3;

    /**
     * Create the steps in every direction, each direction once.
     * 
     * @return The steps.
     */
    static List<Move> createAll()
    {
        final List<Move> moves = new ArrayList<>();
        for (int x = -REACH; x <= REACH; x++)
        {
            for (int y = -REACH; y <= REACH; y++)
            {
                if (getDivisor(Math.abs(x), Math.abs(y)) == 1)
                {
                    moves.add(new Move(x, y, Maths.length(x, y) * Survey.CELL));
                }
            }
        }
        return moves;
    }

    /**
     * Get the greatest common divisor of two numbers.
     * 
     * @param first The first number.
     * @param second The second number.
     * @return The divisor.
     */
    private static int getDivisor(int first, int second)
    {
        return second == 0 ? first : getDivisor(second, first % second);
    }

    /**
     * Get the number of cells it crosses.
     * 
     * @return The count, 1 for a neighbor.
     */
    int getParts()
    {
        return Math.max(Math.abs(x), Math.abs(y));
    }
}
