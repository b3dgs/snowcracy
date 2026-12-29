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

import com.b3dgs.snowcracy.numeric.Grid;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.numeric.Noise;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * What the planners know of the ground: a square of cells, each with its altitude, its slope and whether it is seen on
 * the map. A cell is its index, row by row.
 */
final class Survey
{
    // CHECKSTYLE OFF: MagicNumber (limits of the ground, each read once beside what it limits)

    /** Columns and rows of cells. */
    static final int SIDE = 250;
    /** The number of cells. */
    static final int COUNT = SIDE * SIDE;
    /** The side of a cell, in meters. */
    static final double CELL = Terrain.SIZE / SIDE;
    /** The number of patterns that make the ways wander. */
    static final int VARIETIES = 4;

    /**
     * Get the place of the middle of a cell.
     * 
     * @param cell The cell.
     * @return The place.
     */
    static Place getPlace(int cell)
    {
        return new Place(getU(cell), getV(cell));
    }

    /**
     * Get the column of a cell.
     * 
     * @param cell The cell.
     * @return The column, from left to right.
     */
    static int getColumn(int cell)
    {
        return cell % SIDE;
    }

    /**
     * Get the row of a cell.
     * 
     * @param cell The cell.
     * @return The row, from front to back.
     */
    static int getRow(int cell)
    {
        return cell / SIDE;
    }

    /**
     * Get the place of the middle of a cell from left to right.
     * 
     * @param cell The cell.
     * @return The place, in sides of the area.
     */
    static double getU(int cell)
    {
        return (getColumn(cell) + 0.5) / SIDE;
    }

    /**
     * Get the place of the middle of a cell from front to back.
     * 
     * @param cell The cell.
     * @return The place, in sides of the area.
     */
    static double getV(int cell)
    {
        return (getRow(cell) + 0.5) / SIDE;
    }

    /**
     * Get the cell at a place, the nearest one out of the area.
     * 
     * @param u The place from left to right.
     * @param v The place from front to back.
     * @return The cell.
     */
    static int getCell(double u, double v)
    {
        return Maths.clamp((int) (v * SIDE), 0, SIDE - 1) * SIDE + Maths.clamp((int) (u * SIDE), 0, SIDE - 1);
    }

    /**
     * Get the distance between two cells.
     * 
     * @param first The first cell.
     * @param second The second cell.
     * @return The distance, in meters.
     */
    static double getDistance(int first, int second)
    {
        final int columns = getColumn(first) - getColumn(second);
        final int rows = getRow(first) - getRow(second);
        return Maths.length(columns, rows) * CELL;
    }

    /**
     * Tell whether a cell is away from the edges of the area.
     * 
     * @param cell The cell.
     * @param margin The cells kept from the edges.
     * @return <code>true</code> if it is away from them.
     */
    static boolean isInside(int cell, int margin)
    {
        final int column = cell % SIDE;
        final int row = cell / SIDE;
        return Math.min(column, row) >= margin && Math.max(column, row) < SIDE - margin;
    }

    /**
     * Get how much a cell is out of favor.
     * 
     * @param noise The noise of the area.
     * @param cell The cell.
     * @param variety The number of the pattern.
     * @return The share, from 0 to 1.
     */
    private static double getWander(Noise noise, int cell, int variety)
    {
        return 0.5 + 0.5 * noise.get(cell % SIDE / 11.0 + variety * 37.7, cell / SIDE / 11.0 + variety * 11.3);
    }

    /** The ground. */
    private final Terrain terrain;
    /** The view of the map. */
    private final Panorama panorama;
    /** The altitude of each cell, in meters. */
    private final Grid altitudes = new Grid(SIDE, SIDE);
    /** The slope of each cell, in meters per meter. */
    private final float[] slopes = new float[COUNT];
    /** The slope of each cell to the right, in meters per meter. */
    private final float[] slopesX = new float[COUNT];
    /** The slope of each cell to the back, in meters per meter. */
    private final float[] slopesY = new float[COUNT];
    /** The column of each cell on the map, in pixels. */
    private final float[] mapX = new float[COUNT];
    /** The line of each cell on the map, in pixels. */
    private final float[] mapY = new float[COUNT];
    /** The cells seen on the map. */
    private final boolean[] visible = new boolean[COUNT];
    /** How much each cell is out of favor, for no other reason than variety. */
    private final float[][] wander = new float[VARIETIES][COUNT];
    /** The cells no run may use. */
    private final boolean[] blocked = new boolean[COUNT];

    /**
     * Survey the ground.
     * 
     * @param terrain The ground.
     * @param panorama The view of the map.
     */
    Survey(Terrain terrain, Panorama panorama)
    {
        super();
        this.terrain = terrain;
        this.panorama = panorama;
        final Pause pause = terrain.getPause();
        for (int i = 0; i < COUNT; i++)
        {
            pause.take(i, SIDE);
            final double u = getU(i);
            final double v = getV(i);
            altitudes.getValues()[i] = (float) terrain.getAltitude(u, v);
            visible[i] = panorama.isVisible(u, v);
            mapX[i] = (float) panorama.getX(u, v);
            mapY[i] = (float) panorama.getY(u, v);
        }
        for (int i = 0; i < COUNT; i++)
        {
            pause.take(i, SIDE);
            measure(i);
            for (int j = 0; j < VARIETIES; j++)
            {
                wander[j][i] = (float) getWander(terrain.getNoise(), i, j);
            }
            blocked[i] = !isFramed(i) || isTooSteep(i) || isWater(i);
        }
    }

    /**
     * Get the ground.
     * 
     * @return The terrain.
     */
    Terrain getTerrain()
    {
        return terrain;
    }

    /**
     * Get the view of the map.
     * 
     * @return The panorama.
     */
    Panorama getPanorama()
    {
        return panorama;
    }

    /**
     * Get the altitude of a cell.
     * 
     * @param cell The cell.
     * @return The altitude, in meters.
     */
    double getAltitude(int cell)
    {
        return altitudes.getValues()[cell];
    }

    /**
     * Get the altitude between the cells.
     * 
     * @param column The column.
     * @param row The row.
     * @return The altitude, in meters.
     */
    double getAltitude(double column, double row)
    {
        return altitudes.sample(column, row);
    }

    /**
     * Get the slope of a cell.
     * 
     * @param cell The cell.
     * @return The slope, in meters per meter.
     */
    double getSlope(int cell)
    {
        return slopes[cell];
    }

    /**
     * Get the slope of a cell to the right.
     * 
     * @param cell The cell.
     * @return The slope, in meters per meter.
     */
    double getSlopeX(int cell)
    {
        return slopesX[cell];
    }

    /**
     * Get the slope of a cell to the back.
     * 
     * @param cell The cell.
     * @return The slope, in meters per meter.
     */
    double getSlopeY(int cell)
    {
        return slopesY[cell];
    }

    /**
     * Get the column of a cell on the map.
     * 
     * @param cell The cell.
     * @return The column, in pixels.
     */
    double getMapX(int cell)
    {
        return mapX[cell];
    }

    /**
     * Get the line of a cell on the map.
     * 
     * @param cell The cell.
     * @return The line, in pixels.
     */
    double getMapY(int cell)
    {
        return mapY[cell];
    }

    /**
     * Get how much a cell is out of favor, for no other reason than variety.
     * 
     * @param cell The cell.
     * @param variety The number of the pattern, under {@link #VARIETIES}.
     * @return The share, from 0 to 1.
     */
    double getWander(int cell, int variety)
    {
        return wander[variety][cell];
    }

    /**
     * Tell whether a cell is seen on the map.
     * 
     * @param cell The cell.
     * @return <code>true</code> if it is seen.
     */
    boolean isVisible(int cell)
    {
        return visible[cell];
    }

    /**
     * Tell whether no run may use a cell.
     * 
     * @param cell The cell.
     * @return <code>true</code> if it is blocked.
     */
    boolean isBlocked(int cell)
    {
        return blocked[cell];
    }

    /**
     * Tell whether something may be built at a cell and be seen on the map.
     * 
     * @param cell The cell.
     * @return <code>true</code> if it may.
     */
    boolean isUsable(int cell)
    {
        return visible[cell] && !blocked[cell];
    }

    /**
     * Tell whether a cell is away from the edges of the map.
     * 
     * @param cell The cell.
     * @return <code>true</code> if it is away from them.
     */
    boolean isFramed(int cell)
    {
        final double x = (double) mapX[cell] / panorama.getWidth();
        final double y = (double) mapY[cell] / panorama.getHeight();
        return Math.abs(x - 0.5) < 0.45 && y > 0.12 && y < 0.95;
    }

    /**
     * Tell whether no cell around another one is higher.
     * 
     * @param cell The cell.
     * @param radius The cells read on each side.
     * @return <code>true</code> if it is the highest one.
     */
    boolean isHighest(int cell, int radius)
    {
        return isHighest(altitudes.getValues(), cell, radius);
    }

    /**
     * Tell whether no value around a cell is higher.
     * 
     * @param values The value of each cell.
     * @param cell The cell.
     * @param radius The cells read on each side.
     * @return <code>true</code> if it is the highest one.
     */
    static boolean isHighest(float[] values, int cell, int radius)
    {
        final int side = 2 * radius + 1;
        for (int i = 0; i < side * side; i++)
        {
            if (values[cell + (i / side - radius) * SIDE + i % side - radius] > values[cell])
            {
                return false;
            }
        }
        return true;
    }

    /**
     * Tell whether a cell is in the lake.
     * 
     * @param cell The cell.
     * @return <code>true</code> in the water.
     */
    boolean isLake(int cell)
    {
        return terrain.isLake(getU(cell), getV(cell));
    }

    /**
     * Measure the slope of a cell from those around it.
     * 
     * @param cell The cell.
     */
    private void measure(int cell)
    {
        final int column = getColumn(cell);
        final int row = getRow(cell);
        final double right = getAltitude(row * SIDE + Math.min(SIDE - 1, column + 1))
                            - getAltitude(row * SIDE + Math.max(0, column - 1));
        final double back = getAltitude(Math.min(SIDE - 1, row + 1) * SIDE + column)
                           - getAltitude(Math.max(0, row - 1) * SIDE + column);
        slopesX[cell] = (float) (right / (2 * CELL));
        slopesY[cell] = (float) (back / (2 * CELL));
        slopes[cell] = (float) (Maths.length(right, back) / (2 * CELL));
    }

    /**
     * Tell whether a cell is too steep for any run.
     * 
     * @param cell The cell.
     * @return <code>true</code> if it is too steep.
     */
    private boolean isTooSteep(int cell)
    {
        return slopes[cell] > 0.74 || terrain.getSlope(getU(cell) * Terrain.SIZE, getV(cell) * Terrain.SIZE) > 78;
    }

    /**
     * Tell whether a cell is in the lake or in the river.
     * 
     * @param cell The cell.
     * @return <code>true</code> in the water.
     */
    private boolean isWater(int cell)
    {
        return isLake(cell) || Math.abs(getV(cell) - terrain.getValley(getU(cell))) < 0.004;
    }
}
