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
package com.b3dgs.snowcracy.townview;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.town.Cell;
import com.b3dgs.snowcracy.town.TownGround;
import com.b3dgs.snowcracy.viewer.Movable;

/**
 * How the town is seen. A cell is a diamond twice as wide as high: its columns go down to the right, its rows up to
 * the right. The places are counted in half cells, across (the column and the row added) and down (the column without
 * the row). The size of a cell is always whole, so that the pictures are drawn pixel for pixel.
 */
public final class TownCamera implements Movable
{
    /** The width of a cell in the picture files, in pixels. */
    static final int FULL = 192;
    /** The cells across the whole town. */
    private static final double MOST_ACROSS = 21;
    /** The cells from top to bottom of the whole town, in widths of a cell. */
    private static final double MOST_DOWN = 11.5;
    /** The width of a cell is a multiple of it, in pixels. */
    private static final int STEP = 4;
    /** The least width of a cell, in pixels. */
    private static final int LEAST = 40;
    /** How much closer each level is. */
    private static final double CLOSER = 1.4;
    /** How far the fingers go before the next level. */
    private static final double PINCH = 1.2;
    /** The middle of the town across, in half cells. */
    private static final double MIDDLE = TownGround.SIZE;
    /** How far beside the middle the town is looked at first: a card is over its right side, in half cells. */
    private static final double BESIDE = 5;
    /** How far from the middle the view goes across, in half cells. */
    private static final double FREE_ACROSS = 22;
    /** How far from the middle the view goes down, in half cells. */
    private static final double FREE_DOWN = 20;
    /** Four, the height of half a cell against its width. */
    private static final double QUARTER = 4;

    /** The width of the frame, in pixels. */
    private int width = 1;
    /** The height of the frame, in pixels. */
    private int height = 1;
    /** The width of a cell as it is drawn, in pixels. */
    private int cell = FULL;
    /** The level asked: 0 for the whole town. */
    private int level;
    /** The middle of the view across, in half cells. */
    private double across = MIDDLE;
    /** The middle of the view down, in half cells. */
    private double down;
    /** What the fingers did since the last level. */
    private double pinched = 1;
    /** The column that stays in place, in pixels. */
    private double anchorX;
    /** The line that stays in place, in pixels. */
    private double anchorY;
    /** The column the player looks at, in pixels. */
    private double focusX;
    /** The line the player looks at, in pixels. */
    private double focusY;

    /**
     * Create the camera.
     */
    public TownCamera()
    {
        super();
    }

    /**
     * Take the size of the frame.
     * 
     * @param frameWidth The width, in pixels.
     * @param frameHeight The height, in pixels.
     */
    public void setFrame(int frameWidth, int frameHeight)
    {
        width = frameWidth;
        height = frameHeight;
        anchorX = width / 2.0;
        anchorY = height / 2.0;
        level = Math.min(level, getLast());
    }

    /**
     * Look at the whole town.
     */
    public void reset()
    {
        level = 0;
        across = MIDDLE + BESIDE;
        down = 0;
        anchorX = width / 2.0;
        anchorY = height / 2.0;
    }

    /**
     * Get the width of a cell at a level.
     * 
     * @param index The level.
     * @return The width, in pixels.
     */
    private int getWidth(int index)
    {
        double wide = Math.max(LEAST, Math.max(width / MOST_ACROSS, height / MOST_DOWN));
        for (int i = 0; i < index; i++)
        {
            wide *= CLOSER;
        }
        return (int) Math.ceil(wide / STEP) * STEP;
    }

    /**
     * Get the closest level: the first one with all that the picture files have.
     * 
     * @return The level, 1 at least.
     */
    private int getLast()
    {
        int last = 1;
        while (getWidth(last) < FULL)
        {
            last++;
        }
        return last;
    }

    /**
     * Get the width of a cell the player asks.
     * 
     * @return The width, in pixels.
     */
    int getWanted()
    {
        return level == getLast() ? Math.max(FULL, getWidth(0)) : getWidth(level);
    }

    /**
     * Take the width of a cell the pictures have, around what stays in place.
     * 
     * @param wide The width, in pixels.
     */
    void setCell(int wide)
    {
        if (wide != cell)
        {
            final double u = getAcross(anchorX);
            final double v = getDown(anchorY);
            cell = wide;
            across = u - (anchorX - width / 2.0) * 2 / cell;
            down = v - (anchorY - height / 2.0) * QUARTER / cell;
            clamp();
        }
    }

    /**
     * Get the width of a cell.
     * 
     * @return The width, in pixels.
     */
    int getCell()
    {
        return cell;
    }

    @Override
    public void drag(double right, double low)
    {
        across -= right * 2 / cell;
        down -= low * QUARTER / cell;
        clamp();
    }

    /**
     * Keep the town in the view.
     */
    private void clamp()
    {
        across = Maths.clamp(across, MIDDLE - FREE_ACROSS, MIDDLE + FREE_ACROSS);
        down = Maths.clamp(down, -FREE_DOWN, FREE_DOWN);
    }

    @Override
    public void pinch(double factor, double x, double y)
    {
        pinched *= factor;
        if (pinched > PINCH)
        {
            zoom(1, x, y);
            pinched /= CLOSER;
        }
        else if (pinched < 1 / PINCH)
        {
            zoom(-1, x, y);
            pinched *= CLOSER;
        }
    }

    @Override
    public void release()
    {
        pinched = 1;
    }

    @Override
    public void look(double x, double y)
    {
        focusX = x;
        focusY = y;
    }

    @Override
    public void zoom(int steps, double x, double y)
    {
        level = Maths.clamp(level + steps, 0, getLast());
        anchorX = x;
        anchorY = y;
    }

    @Override
    public double getFocusX()
    {
        return focusX;
    }

    @Override
    public double getFocusY()
    {
        return focusY;
    }

    /**
     * Tell whether it cannot be looked at closer.
     * 
     * @return <code>true</code> at the last level.
     */
    public boolean isClosest()
    {
        return level == getLast();
    }

    /**
     * Tell whether it cannot be looked at from farther.
     * 
     * @return <code>true</code> at the first level.
     */
    public boolean isWhole()
    {
        return level == 0;
    }

    /**
     * Get the column of a place.
     * 
     * @param u The place across, in half cells.
     * @return The column, in pixels.
     */
    int getX(int u)
    {
        return (int) Math.floor(width / 2.0 - across * cell / 2) + u * cell / 2;
    }

    /**
     * Get the line of a place.
     * 
     * @param v The place down, in half cells.
     * @return The line, in pixels.
     */
    int getY(int v)
    {
        return (int) Math.floor(height / 2.0 - down * cell / QUARTER) + v * cell / STEP;
    }

    /**
     * Get the place across of a column.
     * 
     * @param x The column, in pixels.
     * @return The place, in half cells.
     */
    private double getAcross(double x)
    {
        return (x - getX(0)) * 2 / cell;
    }

    /**
     * Get the place down of a line.
     * 
     * @param y The line, in pixels.
     * @return The place, in half cells.
     */
    private double getDown(double y)
    {
        return (y - getY(0)) * QUARTER / cell;
    }

    /**
     * Get the cell at a point.
     * 
     * @param x The column of the point, in pixels.
     * @param y Its line, in pixels.
     * @return The cell, <code>null</code> out of the ground.
     */
    public Cell getCell(double x, double y)
    {
        final int tx = (int) Math.floor((getAcross(x) + getDown(y)) / 2);
        final int ty = (int) Math.floor((getAcross(x) - getDown(y)) / 2);
        return TownGround.isInside(tx, ty) ? new Cell(tx, ty) : null;
    }

    /**
     * Get the width of the frame.
     * 
     * @return The width, in pixels.
     */
    int getFrameWidth()
    {
        return width;
    }

    /**
     * Get the height of the frame.
     * 
     * @return The height, in pixels.
     */
    int getFrameHeight()
    {
        return height;
    }
}
