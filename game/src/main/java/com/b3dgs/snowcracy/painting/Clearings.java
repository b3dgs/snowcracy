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
package com.b3dgs.snowcracy.painting;

import java.util.List;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.Building;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * The ground kept clear of trees: the runs, under the lifts, the roads and the towns.
 */
final class Clearings
{
    /** The cells on each side of a run or of a building. */
    private static final int WIDE = 2;
    /** The places cleared under a lift. */
    private static final int LIFT_STEPS = 330;

    /** The cells on a side of the area. */
    private final int side;
    /** The cells kept clear. */
    private final boolean[] clear;

    /**
     * Clear the ground.
     * 
     * @param terrain The ground.
     * @param resort The resort.
     */
    Clearings(Terrain terrain, Resort resort)
    {
        super();
        side = terrain.getNear().grid().getWidth();
        clear = new boolean[side * side];
        for (final Run run : resort.runs())
        {
            clear(run.path(), WIDE);
        }
        for (final Path road : resort.town().roads())
        {
            clear(road, 1);
        }
        for (final Path street : resort.town().streets())
        {
            clear(street, 1);
        }
        for (final Building building : resort.town().buildings())
        {
            clear(building.x(), building.y(), WIDE);
        }
        for (final Lift lift : resort.lifts())
        {
            final List<GroundPoint> line = resort.getLine(lift);
            for (int i = 1; i < line.size(); i++)
            {
                clear(line.get(i - 1), line.get(i));
            }
        }
    }

    /**
     * Tell whether a cell is kept clear.
     * 
     * @param cell The index of the cell in the ground.
     * @return <code>true</code> if it is.
     */
    boolean isClear(int cell)
    {
        return clear[cell];
    }

    /**
     * Clear a way.
     * 
     * @param path The points of the way.
     * @param radius The cells on each side.
     */
    private void clear(Path path, int radius)
    {
        for (int i = 0; i < path.size(); i++)
        {
            clear(path.getX(i), path.getY(i), radius);
        }
    }

    /**
     * Clear the ground under a straight part of a lift.
     * 
     * @param from The start of the line.
     * @param to The end of the line.
     */
    private void clear(GroundPoint from, GroundPoint to)
    {
        for (int i = 0; i <= LIFT_STEPS; i++)
        {
            final double share = i / (double) LIFT_STEPS;
            clear(Maths.mix(from.x(), to.x(), share), Maths.mix(from.y(), to.y(), share), 0);
        }
    }

    /**
     * Clear a round place.
     * 
     * @param x The place from left to right, in meters.
     * @param y The place from front to back, in meters.
     * @param radius The cells on each side.
     */
    private void clear(double x, double y, int radius)
    {
        final int column = (int) Math.round(x / Terrain.SIZE * (side - 1));
        final int row = (int) Math.round(y / Terrain.SIZE * (side - 1));
        for (int i = Math.max(0, row - radius); i <= Math.min(side - 1, row + radius); i++)
        {
            for (int j = Math.max(0, column - radius); j <= Math.min(side - 1, column + radius); j++)
            {
                final int away = (i - row) * (i - row) + (j - column) * (j - column);
                clear[i * side + j] |= away <= radius * radius;
            }
        }
    }
}
