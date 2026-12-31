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
package com.b3dgs.snowcracy.isometric;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.viewer.Movable;

/**
 * How a ground made of cells is seen from above and from the side. The places are counted in widths of a cell. The
 * size of a cell is always whole, so that the pictures are drawn pixel for pixel.
 */
public abstract class IsometricCamera implements Movable
{
    /** How much closer each level is. */
    private static final double CLOSER = 1.4;
    /** How far the fingers go before the next level. */
    private static final double PINCH = 1.2;

    /** What it looks at. */
    private final Scope scope;
    /** The width of the frame, in pixels. */
    private int width = 1;
    /** The height of the frame, in pixels. */
    private int height = 1;
    /** The width of a cell as it is drawn, in pixels. */
    private int cell;
    /** The level asked: 0 for the whole ground. */
    private int level;
    /** The middle of the view across. */
    private double across;
    /** The middle of the view down. */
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
     * 
     * @param scope What it looks at.
     */
    protected IsometricCamera(Scope scope)
    {
        super();
        this.scope = scope;
        cell = scope.full;
        across = scope.start.x;
        down = scope.start.y;
    }

    /**
     * Take the size of the frame.
     * 
     * @param frameWidth The width, in pixels.
     * @param frameHeight The height, in pixels.
     */
    public final void setFrame(int frameWidth, int frameHeight)
    {
        width = frameWidth;
        height = frameHeight;
        anchorX = width / 2.0;
        anchorY = height / 2.0;
        level = Math.min(level, getLast());
    }

    /**
     * Look at the whole ground.
     */
    public final void reset()
    {
        level = 0;
        across = scope.start.x;
        down = scope.start.y;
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
        double wide = Math.max(scope.least, Math.max(width / scope.most.x, height / scope.most.y));
        for (int i = 0; i < index; i++)
        {
            wide *= CLOSER;
        }
        return (int) Math.ceil(wide / scope.step) * scope.step;
    }

    /**
     * Get the closest level: the first one with all that the picture files have.
     * 
     * @return The level, 1 at least.
     */
    private int getLast()
    {
        int last = 1;
        while (getWidth(last) < scope.full)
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
    public final int getWanted()
    {
        return level == getLast() ? Math.max(scope.full, getWidth(0)) : getWidth(level);
    }

    /**
     * Take the width of a cell the pictures have, around what stays in place.
     * 
     * @param wide The width, in pixels.
     */
    public final void setCell(int wide)
    {
        if (wide != cell)
        {
            final double u = getAcross(anchorX);
            final double v = getDown(anchorY);
            cell = wide;
            across = u - (anchorX - width / 2.0) / cell;
            down = v - (anchorY - height / 2.0) / cell;
            clamp();
        }
    }

    /**
     * Get the width of a cell.
     * 
     * @return The width, in pixels.
     */
    public final int getCell()
    {
        return cell;
    }

    @Override
    public final void drag(double right, double low)
    {
        across -= right / cell;
        down -= low / cell;
        clamp();
    }

    /**
     * Keep the ground in the view.
     */
    private void clamp()
    {
        across = Maths.clamp(across, scope.middle.x - scope.free.x, scope.middle.x + scope.free.x);
        down = Maths.clamp(down, scope.middle.y - scope.free.y, scope.middle.y + scope.free.y);
    }

    @Override
    public final void pinch(double factor, double x, double y)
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
    public final void release()
    {
        pinched = 1;
    }

    @Override
    public final void look(double x, double y)
    {
        focusX = x;
        focusY = y;
    }

    @Override
    public final void zoom(int steps, double x, double y)
    {
        level = Maths.clamp(level + steps, 0, getLast());
        anchorX = x;
        anchorY = y;
    }

    @Override
    public final double getFocusX()
    {
        return focusX;
    }

    @Override
    public final double getFocusY()
    {
        return focusY;
    }

    /**
     * Tell whether it cannot be looked at closer.
     * 
     * @return <code>true</code> at the last level.
     */
    public final boolean isClosest()
    {
        return level == getLast();
    }

    /**
     * Tell whether it cannot be looked at from farther.
     * 
     * @return <code>true</code> at the first level.
     */
    public final boolean isWhole()
    {
        return level == 0;
    }

    /**
     * Get the column of the first corner of the ground.
     * 
     * @return The column, in pixels.
     */
    protected final int getOriginX()
    {
        return (int) Math.floor(width / 2.0 - across * cell);
    }

    /**
     * Get the line of the first corner of the ground.
     * 
     * @return The line, in pixels.
     */
    protected final int getOriginY()
    {
        return (int) Math.floor(height / 2.0 - down * cell);
    }

    /**
     * Get the place across of a column.
     * 
     * @param x The column, in pixels.
     * @return The place, in widths of a cell.
     */
    protected final double getAcross(double x)
    {
        return (x - getOriginX()) / cell;
    }

    /**
     * Get the place down of a line.
     * 
     * @param y The line, in pixels.
     * @return The place, in widths of a cell.
     */
    protected final double getDown(double y)
    {
        return (y - getOriginY()) / cell;
    }

    /**
     * Get the width of the frame.
     * 
     * @return The width, in pixels.
     */
    public final int getFrameWidth()
    {
        return width;
    }

    /**
     * Get the height of the frame.
     * 
     * @return The height, in pixels.
     */
    public final int getFrameHeight()
    {
        return height;
    }

    /**
     * What a camera looks at.
     * 
     * @param full The width of a cell in the picture files, in pixels.
     * @param step The width of a cell is a multiple of it, in pixels.
     * @param least The smallest width of a cell where its pictures can be read, in pixels.
     * @param most The size of the whole ground.
     * @param middle The middle of the ground.
     * @param start What is looked at first.
     * @param free How far from the middle the view goes.
     */
    public record Scope(int full, int step, int least, Place most, Place middle, Place start, Place free)
    {
        // Values only.
    }

    /**
     * A place or a size, in widths of a cell.
     * 
     * @param x It across.
     * @param y It down.
     */
    public record Place(double x, double y)
    {
        // Values only.
    }
}
