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
package com.b3dgs.snowcracy.hud;

import java.util.List;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.overlay.Fonts;

/**
 * A signpost at an edge of the map, as those of the mountain paths: an arrow to the resort beside, where the map
 * unfolds, or over the ridge, where it turns to its other side.
 */
final class PanelSign
{
    // CHECKSTYLE OFF: MagicNumber (the colors and the shape of the sign)
    /** The color of the sign, the one of the signposts of the paths. */
    private static final int COLOR = 0xFFFFC928;
    /** Its color while the map unfolds. */
    private static final int BUSY = 0xFFE6E9EF;
    /** The color of its text. */
    private static final int INK = 0xFF122C5C;
    /** The length of its tip, in shares of its height. */
    private static final double TIP = 0.42;
    /** The numbers of the corners of the tip: a column and a line for each one. */
    private static final int POINTS = 6;

    /** What the signs ask, from the left to the right. */
    private static final Command[] COMMANDS =
    {
        Command.LEFTWARD, Command.ACROSS, Command.RIGHTWARD
    };

    /** The text. */
    private final Label label;
    /** What it asks. */
    private final Command command;
    /** Its side: -1 at the left, 1 at the right, 0 over the ridge. */
    private final int side;
    /** The corners of the tip, in pixels. */
    private final float[] corners = new float[POINTS];
    /** Whether there is a resort on this side. */
    private boolean shown;
    /** The color. */
    private int ground = COLOR;
    /** The first column, in pixels. */
    private double left;
    /** The first line, in pixels. */
    private double top;

    /**
     * Create the sign.
     * 
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param side Its side: -1 at the left, 1 at the right, 0 over the ridge.
     */
    PanelSign(TextureStore textures, Fonts fonts, int side)
    {
        super();
        label = new Label(textures, fonts);
        this.side = side;
        command = COMMANDS[side + 1];
    }

    /**
     * Show the way to a resort.
     * 
     * @param way The resort, <code>null</code> to show nothing.
     * @param size The size of the letters, in pixels.
     */
    void show(PanelWay way, int size)
    {
        shown = way != null;
        if (shown)
        {
            ground = way.busy() ? BUSY : COLOR;
            label.show(List.of(way.name(), way.note()), size, ground, INK);
        }
    }

    /**
     * Give the place.
     * 
     * @param edge The column of its edge on its side, in pixels.
     * @param y The first line, in pixels.
     */
    void setPlace(double edge, double y)
    {
        left = Math.floor(side < 0 ? edge : edge - getWidth());
        top = Math.floor(y);
    }

    /**
     * Tell whether there is a resort on this side.
     * 
     * @return <code>true</code> if there is.
     */
    boolean isShown()
    {
        return shown;
    }

    /**
     * Get the first line.
     * 
     * @return The line, in pixels.
     */
    double getTop()
    {
        return top;
    }

    /**
     * Get the first column.
     * 
     * @return The column, in pixels.
     */
    double getLeft()
    {
        return left;
    }

    /**
     * Get the width, tip included.
     * 
     * @return The width, in pixels.
     */
    double getWidth()
    {
        return label.getWidth() + (side == 0 ? 0 : getTip());
    }

    /**
     * Get the height.
     * 
     * @return The height, in pixels.
     */
    double getHeight()
    {
        return label.getHeight() + (side == 0 ? getTip() : 0);
    }

    /**
     * Get the length of the tip.
     * 
     * @return The length, in pixels.
     */
    private double getTip()
    {
        return Math.ceil(TIP * label.getHeight());
    }

    /**
     * Find the sign at a point.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return The command, <code>null</code> if the point is not on it.
     */
    Command find(double x, double y)
    {
        final boolean across = x >= left && x < left + getWidth();
        final boolean down = y >= top && y < top + getHeight();
        return across && down ? command : null;
    }

    /**
     * Place a corner of the tip.
     * 
     * @param index The number of the corner.
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     */
    private void setPoint(int index, double x, double y)
    {
        corners[2 * index] = (float) x;
        corners[2 * index + 1] = (float) y;
    }

    /**
     * Draw the sign.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param hover The light under the pointer.
     */
    void draw(CommandBuffer commands, Shapes shapes, Hover hover)
    {
        final double start = side < 0 ? left + getTip() : left;
        final double base = side < 0 ? start : start + label.getWidth();
        final double line = side == 0 ? top + getTip() : top;
        if (side == 0)
        {
            final double middle = left + getWidth() / 2;
            setPoint(0, middle - 2 * getTip(), line);
            setPoint(1, middle, top);
            setPoint(2, middle + 2 * getTip(), line);
        }
        else
        {
            setPoint(0, base, top);
            setPoint(1, base + side * getTip(), top + getHeight() / 2);
            setPoint(2, base, top + getHeight());
        }
        shapes.color(ground).fillPolygon(commands, corners);
        label.draw(commands, (float) start, (float) line);
        hover.draw(commands, shapes, start, line, label.getWidth(), label.getHeight());
    }

    /**
     * Release the texture.
     */
    void close()
    {
        label.close();
    }
}
