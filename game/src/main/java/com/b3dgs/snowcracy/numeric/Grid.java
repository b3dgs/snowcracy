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
package com.b3dgs.snowcracy.numeric;

/**
 * Rectangle of values, row by row, read between its cells.
 */
public final class Grid
{
    /** Kept under the last cell, so that a sample always has a next cell. */
    private static final double EDGE = 1.0001;
    /** Times a blur is done: twice is close to a Gaussian one. */
    private static final int BLUR_PASSES = 2;
    /** Cells of a side read by a cubic sample. */
    private static final int CUBIC = 4;

    /**
     * Get the cubic curve through two values, bent by those around them.
     * 
     * @param values The value before, the two values and the value after.
     * @param share The share of the way between the two values, from 0 to 1.
     * @return The value.
     */
    private static double getCubic(double[] values, double share)
    {
        return Maths.bend(values[0], values[1], values[2], values[CUBIC - 1], share);
    }

    /** The number of columns. */
    private final int width;
    /** The number of rows. */
    private final int height;
    /** The values, row by row. */
    private final float[] values;

    /**
     * Create a grid of zeros.
     * 
     * @param width The number of columns.
     * @param height The number of rows.
     */
    public Grid(int width, int height)
    {
        this(width, height, new float[width * height]);
    }

    /**
     * Create a grid over values.
     * 
     * @param width The number of columns.
     * @param height The number of rows.
     * @param values The values, row by row, not copied.
     */
    public Grid(int width, int height, float[] values)
    {
        super();
        this.width = width;
        this.height = height;
        this.values = values;
    }

    /**
     * Get the number of columns.
     * 
     * @return The width.
     */
    public int getWidth()
    {
        return width;
    }

    /**
     * Get the number of rows.
     * 
     * @return The height.
     */
    public int getHeight()
    {
        return height;
    }

    /**
     * Get the values, to read and write them in a loop.
     * 
     * @return The values themselves, row by row.
     */
    public float[] getValues()
    {
        return values;
    }

    /**
     * Get the value of the cell nearest to a place, the nearest edge out of the grid.
     * 
     * @param x The column.
     * @param y The row.
     * @return The value.
     */
    public float getNearest(double x, double y)
    {
        return values[getNearestIndex(x, y)];
    }

    /**
     * Get the index of the cell nearest to a place, the nearest edge out of the grid.
     * 
     * @param x The column.
     * @param y The row.
     * @return The index in the values.
     */
    public int getNearestIndex(double x, double y)
    {
        return Maths.clamp((int) Math.round(y), 0, height - 1) * width
               + Maths.clamp((int) Math.round(x), 0, width - 1);
    }

    /**
     * Get the value between the four cells around a place, the nearest edge out of the grid.
     * 
     * @param x The column.
     * @param y The row.
     * @return The value.
     */
    public double sample(double x, double y)
    {
        final double px = Maths.clamp(x, 0, width - EDGE);
        final double py = Maths.clamp(y, 0, height - EDGE);
        final int column = (int) px;
        final int row = (int) py;
        final double s = px - column;
        final double t = py - row;
        final int k = row * width + column;
        final int next = k + width;
        return (values[k] * (1 - s) + values[k + 1] * s) * (1 - t)
               + (values[next] * (1 - s) + values[next + 1] * s) * t;
    }

    /**
     * Get the value at a place, along smooth curves through the 16 cells around it, the nearest edge out of the grid.
     * 
     * @param x The column.
     * @param y The row.
     * @return The value.
     */
    public double sampleSmooth(double x, double y)
    {
        final double px = Maths.clamp(x, 0, width - EDGE);
        final double py = Maths.clamp(y, 0, height - EDGE);
        final int column = (int) px;
        final int row = (int) py;
        final double share = py - row;
        final int above = Math.max(0, row - 1) * width;
        final int under = Math.min(height - 1, row + 2) * width;
        return Maths.bend(getCubic(above, column, px - column),
                          getCubic(row * width, column, px - column),
                          getCubic((row + 1) * width, column, px - column),
                          getCubic(under, column, px - column),
                          share);
    }

    /**
     * Get the value at a place of a row, along the smooth curve through the 4 cells around it.
     * 
     * @param start The index of the first cell of the row.
     * @param column The cell before the place.
     * @param share The share of the way to the next cell.
     * @return The value.
     */
    private double getCubic(int start, int column, double share)
    {
        return Maths.bend(values[start + Math.max(0, column - 1)],
                          values[start + column],
                          values[start + column + 1],
                          values[start + Math.min(width - 1, column + 2)],
                          share);
    }

    /**
     * Get the grid blurred.
     * 
     * @param radius The radius of the blur, in cells.
     * @return A new grid.
     */
    public Grid blur(int radius)
    {
        Grid result = this;
        for (int pass = 0; pass < BLUR_PASSES; pass++)
        {
            result = result.blurRows(radius).blurColumns(radius);
        }
        return result;
    }

    /**
     * Get a square grid read again at another size, along smooth curves.
     * 
     * @param size The new number of columns and rows.
     * @return A new grid.
     */
    public Grid resize(int size)
    {
        final Grid result = new Grid(size, size);
        final double step = (width - 1.0) / (size - 1.0);
        final double[] columns = new double[CUBIC];
        final double[] rows = new double[CUBIC];
        for (int y = 0; y < size; y++)
        {
            for (int x = 0; x < size; x++)
            {
                result.values[y * size + x] = (float) getCubic(x * step, y * step, columns, rows);
            }
        }
        return result;
    }

    /**
     * Get the value at a place, along smooth curves through the cells around it.
     * 
     * @param x The column.
     * @param y The row.
     * @param columns Work array.
     * @param rows Work array.
     * @return The value.
     */
    private double getCubic(double x, double y, double[] columns, double[] rows)
    {
        final int column = Math.min((int) x, width - 1);
        final int row = Math.min((int) y, height - 1);
        for (int j = 0; j < CUBIC; j++)
        {
            final int start = Maths.clamp(row + j - 1, 0, height - 1) * width;
            for (int i = 0; i < CUBIC; i++)
            {
                columns[i] = values[start + Maths.clamp(column + i - 1, 0, width - 1)];
            }
            rows[j] = getCubic(columns, x - column);
        }
        return getCubic(rows, y - row);
    }

    /**
     * Get the grid with each value replaced by the mean of those beside it on its row.
     * 
     * @param radius The values read on each side.
     * @return A new grid.
     */
    private Grid blurRows(int radius)
    {
        final Grid result = new Grid(width, height);
        for (int y = 0; y < height; y++)
        {
            blurLine(result.values, new Line(y * width, 1, width), radius);
        }
        return result;
    }

    /**
     * Get the grid with each value replaced by the mean of those above and under it.
     * 
     * @param radius The values read on each side.
     * @return A new grid.
     */
    private Grid blurColumns(int radius)
    {
        final Grid result = new Grid(width, height);
        for (int x = 0; x < width; x++)
        {
            blurLine(result.values, new Line(x, width, height), radius);
        }
        return result;
    }

    /**
     * Write the running mean of a row or a column.
     * 
     * @param target The values written.
     * @param line The row or the column.
     * @param radius The values read on each side.
     */
    private void blurLine(float[] target, Line line, int radius)
    {
        final int last = line.count - 1;
        double sum = 0;
        for (int i = -radius; i <= radius; i++)
        {
            sum += values[line.start + Maths.clamp(i, 0, last) * line.step];
        }
        for (int i = 0; i <= last; i++)
        {
            target[line.start + i * line.step] = (float) (sum / (2 * radius + 1));
            sum += (double) values[line.start + Maths.clamp(i + radius + 1, 0, last) * line.step]
                   - values[line.start + Maths.clamp(i - radius, 0, last) * line.step];
        }
    }

    /**
     * A row or a column in the values.
     * 
     * @param start The index of its first value.
     * @param step The distance between two of its values.
     * @param count The number of its values.
     */
    private record Line(int start, int step, int count)
    {
        // Values only.
    }
}
