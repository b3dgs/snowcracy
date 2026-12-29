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

import com.b3dgs.snowcracy.numeric.Field;
import com.b3dgs.snowcracy.numeric.Grid;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.terrain.Sun;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * What the light needs to know of a part of the ground.
 * 
 * @param heights The altitudes, in meters.
 * @param slopeX The slopes to the right, in meters per meter.
 * @param slopeY The slopes to the back, in meters per meter.
 * @param softX The slopes to the right without the details.
 * @param softY The slopes to the back without the details.
 * @param curves How much each place is over the ground around it, from -1 in a hollow to 1 on a crest.
 * @param shadows How deep each place is in a shadow, from 0 in the light to 1.
 */
record Relief(Field heights, Grid slopeX, Grid slopeY, Grid softX, Grid softY, Grid curves, Grid shadows)
{
    // CHECKSTYLE OFF: MagicNumber (weights of the light, each read once beside what it weighs)

    /** The most cells from a place to what throws a shadow on it. */
    private static final int REACH = 130;

    /**
     * Create the relief of the ski area.
     * 
     * @param terrain The ground.
     * @return The relief.
     */
    static Relief createNear(Terrain terrain)
    {
        final Pause pause = terrain.getPause();
        final Field field = terrain.getNear();
        final Grid grid = field.grid();
        final Field soft = field.with(grid.blur(3));
        pause.take();
        final Grid near = grid.blur(2);
        pause.take();
        final Grid wide = grid.blur(9);
        pause.take();
        final Grid curves = new Grid(grid.getWidth(), grid.getHeight());
        for (int i = 0; i < curves.getValues().length; i++)
        {
            final double curve = ((double) near.getValues()[i] - wide.getValues()[i]) / 45;
            curves.getValues()[i] = (float) Maths.clamp(curve, -1, 1);
        }
        return new Relief(field,
                          getSlopes(field, pause, 1, 0),
                          getSlopes(field, pause, 0, 1),
                          getSlopes(soft, pause, 1, 0),
                          getSlopes(soft, pause, 0, 1),
                          curves,
                          getShadows(field.with(grid.blur(1)), terrain.getSun(), pause));
    }

    /**
     * Create the relief of the far ranges.
     * 
     * @param terrain The ground.
     * @return The relief.
     */
    static Relief createFar(Terrain terrain)
    {
        final Pause pause = terrain.getPause();
        final Field field = terrain.getFar();
        final Grid slopeX = getSlopes(field, pause, 1, 0);
        final Grid slopeY = getSlopes(field, pause, 0, 1);
        return new Relief(field,
                          slopeX,
                          slopeY,
                          slopeX,
                          slopeY,
                          new Grid(slopeX.getWidth(), slopeX.getHeight()),
                          getShadows(field, terrain.getSun(), pause));
    }

    /**
     * Get the slopes in a direction.
     * 
     * @param field The altitudes, in meters.
     * @param pause Cuts the computation into slices.
     * @param dx The columns to the next place, 0 or 1.
     * @param dy The rows to the next place, 0 or 1.
     * @return The slopes, in meters per meter.
     */
    private static Grid getSlopes(Field field, Pause pause, int dx, int dy)
    {
        final Grid grid = field.grid();
        final Grid slopes = new Grid(grid.getWidth(), grid.getHeight());
        final double cell = Terrain.SIZE * (dx * field.getCellWidth() + dy * field.getCellDepth());
        for (int y = 0; y < grid.getHeight(); y++)
        {
            pause.take();
            for (int x = 0; x < grid.getWidth(); x++)
            {
                final int x0 = Math.max(0, x - dx);
                final int y0 = Math.max(0, y - dy);
                final int x1 = Math.min(grid.getWidth() - 1, x + dx);
                final int y1 = Math.min(grid.getHeight() - 1, y + dy);
                final double rise = (double) grid.getValues()[y1 * grid.getWidth() + x1]
                                    - grid.getValues()[y0 * grid.getWidth() + x0];
                slopes.getValues()[y * grid.getWidth() + x] = (float) (rise / ((x1 - x0 + y1 - y0) * cell));
            }
        }
        return slopes;
    }

    /**
     * Get the shadows of the relief.
     * 
     * @param field The altitudes, in meters.
     * @param light The light.
     * @param pause Cuts the computation into slices.
     * @return How deep each place is in a shadow, from 0 in the light to 1.
     */
    private static Grid getShadows(Field field, Sun light, Pause pause)
    {
        final Grid shadows = new Grid(field.grid().getWidth(), field.grid().getHeight());
        final double cell = field.getCellWidth() * Terrain.SIZE;
        for (int i = 0; i < shadows.getValues().length; i++)
        {
            pause.take(i, shadows.getWidth());
            shadows.getValues()[i] = (float) Math.min(1, getDepth(field.grid(), i, cell, light) / 70);
        }
        return shadows;
    }

    /**
     * Get the height between a place and the light over it.
     * 
     * @param grid The altitudes, in meters.
     * @param index The index of the place.
     * @param cell The distance between two columns, in meters.
     * @param light The light.
     * @return The height, in meters, 0 in the light.
     */
    private static double getDepth(Grid grid, int index, double cell, Sun light)
    {
        final int width = grid.getWidth();
        final int row = index / width;
        final double length = light.getGroundLength();
        final double dx = light.x() / length;
        final double dy = light.y() / length;
        final double drop = light.z() / length * cell;
        double deepest = 0;
        int step = 2;
        while (step < REACH)
        {
            final int x = (int) Math.round(index % width + step * dx);
            final int y = (int) Math.round(row + step * dy);
            if (Math.min(x, y) < 0 || x >= width || y >= grid.getHeight())
            {
                step = REACH;
            }
            else
            {
                deepest = Math.max(deepest, grid.getValues()[y * width + x] - grid.getValues()[index] - step * drop);
                step += getStep(step);
            }
        }
        return deepest;
    }

    /**
     * Get the cells to the next place read. The far ones matter less.
     * 
     * @param step The cells from the first place.
     * @return The number of cells.
     */
    private static int getStep(int step)
    {
        if (step < 16)
        {
            return 1;
        }
        return step < 50 ? 3 : 6;
    }
}
