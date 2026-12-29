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

import com.b3dgs.snowcracy.numeric.Field;
import com.b3dgs.snowcracy.numeric.Grid;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.numeric.Noise;
import com.b3dgs.snowcracy.numeric.Pause;

/**
 * The rivers of the massif: they carve joined valley lines in its shape, down to a bounded depth.
 */
final class RiverErosion
{
    // CHECKSTYLE OFF: MagicNumber (weights that shape the mountain, each read once beside what it shapes)

    /** Columns and rows of the ground during the erosion. */
    private static final int SIZE = 256;
    /** Steps of erosion. */
    private static final int STEPS = 14;
    /** Cells to drain before a river cuts the ground. */
    private static final double SOURCE = 22;
    /** Steepest side of a river, in meters per meter. */
    private static final double STEEPEST = 1.3;
    /** Distance between two cells, in meters. */
    private static final double CELL = Terrain.SIZE / (SIZE - 1);

    /** The shape of the massif. */
    private final Massif massif;
    /** The ranges behind it. */
    private final Field far;
    /** The noise of the area. */
    private final Noise noise;
    /** Cuts the computation into slices. */
    private final Pause pause;
    /** The ground before the erosion. */
    private final float[] before = new float[SIZE * SIZE];
    /** The ground. */
    private final Grid ground = new Grid(SIZE, SIZE);
    /** The way of the water. */
    private final Drainage drainage;

    /**
     * Create the erosion and carve the ground.
     * 
     * @param massif The shape of the massif.
     * @param far The ranges behind it.
     * @param noise The noise of the area.
     * @param pause Cuts the computation into slices.
     */
    RiverErosion(Massif massif, Field far, Noise noise, Pause pause)
    {
        super();
        this.massif = massif;
        this.far = far;
        this.noise = noise;
        this.pause = pause;
        drainage = new Drainage(SIZE, fill(), pause);
        for (int step = 0; step < STEPS; step++)
        {
            drainage.update(ground.getValues());
            carve();
        }
    }

    /**
     * Get the carved ground.
     * 
     * @return The heights over the lowest ground, in meters.
     */
    Grid getGround()
    {
        final Grid cuts = new Grid(SIZE, SIZE);
        final float[] cut = cuts.getValues();
        for (int i = 0; i < cut.length; i++)
        {
            cut[i] = (float) ((double) before[i] - ground.getValues()[i]);
        }
        // The cuts are widened into soft valleys.
        final float[] wide = cuts.blur(1).blur(1).getValues();
        final Grid result = new Grid(SIZE, SIZE);
        for (int i = 0; i < cut.length; i++)
        {
            result.getValues()[i] = (float) (before[i] - 0.18 * cut[i] - wide[i]);
        }
        return result;
    }

    /**
     * Get the water of each cell.
     * 
     * @return The logarithm in base 2 of the cells it drains: high along the valley lines.
     */
    Grid getFlow()
    {
        final Grid flow = new Grid(SIZE, SIZE);
        for (int i = 0; i < flow.getValues().length; i++)
        {
            flow.getValues()[i] = (float) Maths.log2(drainage.getArea(i));
        }
        return flow;
    }

    /**
     * Fill the ground with the shape of the massif.
     * 
     * @return The cells where the water leaves: the edges and the river of the valley.
     */
    private boolean[] fill()
    {
        final float[] values = ground.getValues();
        final Field field = Field.ofArea(ground);
        final boolean[] outlets = new boolean[values.length];
        for (int i = 0; i < values.length; i++)
        {
            pause.take(i, SIZE);
            final int column = i % SIZE;
            final int row = i / SIZE;
            final double u = field.getU(column);
            final double v = field.getV(row);
            before[i] = (float) getHeight(u, v);
            final boolean edge = column % (SIZE - 1) == 0 || row % (SIZE - 1) == 0;
            final boolean river = Math.abs(v - massif.getValley(u)) * (SIZE - 1) <= 0.5;
            outlets[i] = edge || river;
            values[i] = river && !edge ? (float) massif.getFloor(u) : before[i];
        }
        return outlets;
    }

    /**
     * Get the height before the erosion, joined at the back to the ranges, with small bumps that make the water wander:
     * on an even slope it would run in straight furrows.
     * 
     * @param u The place from left to right.
     * @param v The place from front to back.
     * @return The height, in meters.
     */
    private double getHeight(double u, double v)
    {
        final double back = Terrain.getBack(v);
        final double near = massif.getHeight(u, v);
        final double height = back > 0 ? Maths.mix(near, far.get(u, v), back) : near;
        final double bumps = 15 * noise.getFractal(u * 27 + 5, v * 27 + 9, 3) + 5 * noise.get(u * 118, v * 118);
        return height + bumps * Maths.smooth(20, 160, height);
    }

    /**
     * Cut the ground under the water, from the outlets up.
     */
    private void carve()
    {
        final float[] values = ground.getValues();
        for (int i = 0; i < drainage.getCount(); i++)
        {
            final int cell = drainage.getCell(i);
            if (!drainage.isOutlet(cell))
            {
                final double low = values[drainage.getReceiver(cell)];
                final double distance = drainage.getDistance(cell);
                final double flow = 0.9 * Math.sqrt(Math.max(0, drainage.getArea(cell) - SOURCE)) / distance;
                final double cut = (values[cell] + flow * low) / (1 + flow);
                final double deepest = before[cell] - (18 + 0.075 * before[cell]);
                final double carved = Math.max(cut, deepest);
                final double height = Math.min(carved, low + distance * CELL * STEEPEST);
                final double lowest = Math.max(height, low + 0.01);
                values[cell] = (float) Math.min(values[cell], lowest);
            }
        }
    }
}
