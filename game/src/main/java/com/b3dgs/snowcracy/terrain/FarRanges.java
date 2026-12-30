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

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.numeric.Field;
import com.b3dgs.snowcracy.numeric.Grid;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.numeric.Noise;
import com.b3dgs.snowcracy.numeric.Pause;

/**
 * The ranges behind the ski area, each higher than the one before it. They rise while the rivers cut them and their
 * steep sides slide, which leaves the sharp crests and spurs of real mountains.
 */
final class FarRanges
{
    // CHECKSTYLE OFF: MagicNumber (weights that shape the mountains, each read once beside what it shapes)

    /** The number of ranges. */
    private static final int COUNT = 4;
    /** The depth of each range, in sides of the ski area. */
    private static final double[] RANGE_DEPTHS =
    {
        1.1, 1.5, 2.0, 2.62
    };
    /** Half the width of each range, in sides of the ski area. */
    private static final double[] WIDTHS =
    {
        0.24, 0.3, 0.36, 0.44
    };
    /** The height of each range against the massif. */
    private static final double[] RANGE_HEIGHTS =
    {
        0.95, 1.2, 1.5, 1.85
    };
    /** Columns of the ground. */
    private static final int WIDTH = 440;
    /** Rows of the ground. */
    private static final int HEIGHT = 608;
    /** Steps of erosion on the ground at half its size. */
    private static final int COARSE_STEPS = 34;
    /** Steps of erosion on the ground at its size. */
    private static final int FINE_STEPS = 6;
    /** Steps between two searches of the way of the water, which changes slowly. */
    private static final int DRAINAGE_STEPS = 3;

    /**
     * Create the place of the ranges, larger than the ski area and behind it.
     * 
     * @param width The number of columns.
     * @param height The number of rows.
     * @param values The values, row by row.
     * @return The field.
     */
    private static Field createField(int width, int height, float[] values)
    {
        return new Field(new Grid(width, height, values), -0.38, 1.38, 0.86, 3.3);
    }

    /**
     * Get the place on the first panel of the map, whose ranges go on over the other ones.
     * 
     * @param fold The fold with the first panel, <code>null</code> on this one.
     * @param u The place from left to right.
     * @param v The place from front to back.
     * @return The place from left to right on the first panel.
     */
    private static double getFirstU(Fold fold, double u, double v)
    {
        return fold == null ? u : fold.getFirstU(u, v);
    }

    /** The noise of the area. */
    private final Noise noise;
    /** Cuts the computation into slices. */
    private final Pause pause;
    /** The depth of each range. */
    private final double[] depths = new double[COUNT];
    /** The height of each range, in meters. */
    private final double[] heights = new double[COUNT];
    /** The number of summits of each range along its line. */
    private final double[] summits = new double[COUNT];
    /** The height of the ranges against the one their erosion gives, 0 before they are built. */
    private double scale;

    /**
     * Create the ranges.
     * 
     * @param noise The noise of the area.
     * @param random The generator of the area.
     * @param rise The height of the massif over its valley, in meters.
     * @param pause Cuts the computation into slices.
     */
    FarRanges(Noise noise, RandomSource random, double rise, Pause pause)
    {
        super();
        this.noise = noise;
        this.pause = pause;
        for (int i = 0; i < COUNT; i++)
        {
            depths[i] = RANGE_DEPTHS[i] + 0.08 * (random.nextDouble() - 0.5);
            heights[i] = rise * RANGE_HEIGHTS[i] * (0.9 + 0.22 * random.nextDouble());
            summits[i] = 3 + 2 * random.nextDouble();
        }
    }

    /**
     * Build the ground.
     * 
     * @param floor The height of its valleys, in meters.
     * @return The heights over the valley of the ski area, in meters.
     */
    Field build(double floor)
    {
        final Field fine = raise(null);

        final float[] values = fine.grid().getValues();
        final float[] soft = fine.grid().blur(1).getValues();
        double highest = 0;
        for (final float value : values)
        {
            highest = Math.max(highest, value);
        }
        scale = heights[COUNT - 1] * 0.84 / highest;
        finish(values, soft, floor);
        return fine;
    }

    /**
     * Build the ground of another panel of the map, where the same ranges go on.
     * 
     * @param floor The height of the valleys, in meters.
     * @param fold The fold with the panel of these ranges.
     * @param first The heights of the panel of these ranges, over the valley of its ski area.
     * @param base What is added to these heights, in meters.
     * @return The heights over the valley of the ski area, in meters.
     */
    Field build(double floor, Fold fold, Field first, double base)
    {
        final Field fine = raise(fold);
        final float[] values = fine.grid().getValues();
        finish(values, fine.grid().blur(1).getValues(), floor);
        fold(fine, first, fold, base);
        return fine;
    }

    /**
     * Raise the ranges and cut them.
     * 
     * @param fold The fold with the first panel of the map, <code>null</code> on this one.
     * @return The ground, not at its height.
     */
    private Field raise(Fold fold)
    {
        final Field coarse = createField(WIDTH / 2, HEIGHT / 2, new float[WIDTH / 2 * (HEIGHT / 2)]);
        fill(coarse, fold);
        erode(coarse, COARSE_STEPS, fold);

        final Field fine = createField(WIDTH, HEIGHT, new float[WIDTH * HEIGHT]);
        refine(coarse.grid(), fine.grid());
        erode(fine, FINE_STEPS, fold);
        return fine;
    }

    /**
     * Give the ranges their height.
     * 
     * @param values The ground, changed.
     * @param soft The same ground, softened.
     * @param floor The height of the valleys, in meters.
     */
    private void finish(float[] values, float[] soft, double floor)
    {
        for (int i = 0; i < values.length; i++)
        {
            values[i] = (float) (floor + scale * (0.7 * values[i] + 0.3 * soft[i]));
        }
    }

    /**
     * Turn the ground beside the fold into the one of the first panel.
     * 
     * @param field The ground, changed.
     * @param first The ground of the first panel.
     * @param fold The fold between both.
     * @param base What the ground of the first panel has more, in meters.
     */
    static void fold(Field field, Field first, Fold fold, double base)
    {
        final int width = field.grid().getWidth();
        final float[] values = field.grid().getValues();
        for (int i = 0; i < values.length; i++)
        {
            final double u = field.getU(i % width);
            final double v = field.getV(i / width);
            final double share = fold.getShare(u, v);
            if (share > 0)
            {
                values[i] = (float) Maths.mix(values[i], first.get(fold.getFirstU(u, v), v) - base, share);
            }
        }
    }

    /**
     * Fill the ground before its erosion: low hills where the ranges will rise.
     * 
     * @param field The ground written.
     * @param fold The fold with the first panel of the map, <code>null</code> on this one.
     */
    private void fill(Field field, Fold fold)
    {
        final int width = field.grid().getWidth();
        final float[] values = field.grid().getValues();
        for (int i = 0; i < values.length; i++)
        {
            final int column = i % width;
            final int row = i / width;
            pause.take(i, width);
            values[i] = (float) (40 * getUplift(getFirstU(fold, field.getU(column), field.getV(row)), field.getV(row))
                                 + 12 * noise.get(column * 0.7, row * 0.7));
        }
    }

    /**
     * Copy the ground to a larger grid, with small bumps.
     * 
     * @param from The ground read.
     * @param to The ground written.
     */
    private void refine(Grid from, Grid to)
    {
        final float[] values = to.getValues();
        for (int i = 0; i < values.length; i++)
        {
            pause.take(i, to.getWidth());
            final int column = i % to.getWidth();
            final int row = i / to.getWidth();
            values[i] = (float) (from.sample(column * (from.getWidth() - 1.0) / (to.getWidth() - 1),
                                             row * (from.getHeight() - 1.0) / (to.getHeight() - 1))
                                 + 9 * noise.get(column * 0.45 + 9, row * 0.45));
        }
    }

    /**
     * Get how fast the ground rises at a place.
     * 
     * @param u The place from left to right.
     * @param v The place from front to back.
     * @return The speed, near 0 between the ranges, about 1 under the great summits.
     */
    private double getUplift(double u, double v)
    {
        double uplift = 0.1;
        for (int i = 0; i < COUNT; i++)
        {
            final double line = depths[i] + 0.09 * noise.get(u * 1.9 + 10 * i, 3.3 + i);
            final double distance = Math.abs(v - line) / WIDTHS[i];
            if (distance < 1)
            {
                final double summit = Maths.pow(0.5 + 0.5 * noise.get(u * summits[i] * 1.25 + 20 * i, 7.7 + i), 1.6);
                uplift = Math.max(uplift,
                                  heights[i] / heights[COUNT - 1] * (0.3 + 0.95 * summit) * (1 - distance * distance));
            }
        }
        return uplift * (0.7 + 0.6 * noise.getRidged(u * 5 + 3, v * 5, 3));
    }

    /**
     * Raise the ground while its rivers cut it.
     * 
     * @param field The ground, changed.
     * @param steps The number of steps.
     * @param fold The fold with the first panel of the map, <code>null</code> on this one.
     */
    private void erode(Field field, int steps, Fold fold)
    {
        final int width = field.grid().getWidth();
        final float[] values = field.grid().getValues();
        final boolean[] outlets = new boolean[values.length];
        final float[] uplift = new float[values.length];
        final float[] steepest = new float[values.length];
        for (int i = 0; i < values.length; i++)
        {
            pause.take(i, width);
            final double v = field.getV(i / width);
            final double u = getFirstU(fold, field.getU(i % width), v);
            outlets[i] = isEdge(field.grid(), i) || isRiver(field, u, v);
            uplift[i] = (float) getUplift(u, v);
            steepest[i] = (float) (0.42 + 0.62 * Maths.smooth(-0.25, 0.4, noise.getFractal(u * 5 + 50, v * 5, 2)));
            values[i] = outlets[i] ? 0 : values[i];
        }
        final Drainage drainage = new Drainage(width, outlets, pause);
        final double cell = field.getCellWidth() * Terrain.SIZE;
        for (int step = 0; step < steps; step++)
        {
            pause.take();
            if (step % DRAINAGE_STEPS == 0)
            {
                drainage.update(values);
            }
            for (int i = 0; i < drainage.getCount(); i++)
            {
                final int k = drainage.getCell(i);
                if (!drainage.isOutlet(k))
                {
                    final double low = values[drainage.getReceiver(k)];
                    final double flow = 0.85 * Math.sqrt(drainage.getArea(k)) / drainage.getDistance(k);
                    values[k] = (float) Math.min((values[k] + 150.0 * uplift[k] + flow * low) / (1 + flow),
                                                 low + drainage.getDistance(k) * cell * steepest[k]);
                }
            }
        }
    }

    /**
     * Tell whether a cell is on the edge of its grid.
     * 
     * @param grid The grid.
     * @param index The index of the cell.
     * @return <code>true</code> on the edge.
     */
    private static boolean isEdge(Grid grid, int index)
    {
        final int column = index % grid.getWidth();
        final int row = index / grid.getWidth();
        return column == 0 || row == 0 || column == grid.getWidth() - 1 || row == grid.getHeight() - 1;
    }

    /**
     * Tell whether a river runs between two ranges at a place.
     * 
     * @param field The ground.
     * @param u The place from left to right.
     * @param v The place from front to back.
     * @return <code>true</code> on a river.
     */
    private boolean isRiver(Field field, double u, double v)
    {
        boolean river = false;
        for (int i = 0; i < COUNT - 1; i++)
        {
            final double line = (depths[i] + depths[i + 1]) / 2
                                + 0.05 * noise.get(u * 2.6 + 7 * i, 21.5 + i)
                                + 0.02 * noise.get(u * 9 + 7 * i, 31.5);
            river |= Math.abs(v - line) / field.getCellDepth() <= 0.6;
        }
        return river;
    }
}
