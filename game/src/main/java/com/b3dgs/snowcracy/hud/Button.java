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

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;

/**
 * A button: a text on a plate, with a frame around it when it is the one in use.
 */
final class Button
{
    /** The color of the frame. */
    private static final int FRAME = 0xFFFFC61E;
    /** The width of the frame, in pixels. */
    private static final float FRAME_WIDTH = 3;

    /** What it asks. */
    private final Command command;
    /** Its text. */
    private final Label label;
    /** The color of the plate. */
    private int ground;
    /** Whether it is the one in use. */
    private boolean used;
    /** The first column, in pixels. */
    private float x;
    /** The first line, in pixels. */
    private float y;
    /** The width, in pixels. */
    private float width;

    /**
     * Create the button.
     * 
     * @param command What it asks.
     * @param label Its text.
     */
    Button(Command command, Label label)
    {
        super();
        this.command = command;
        this.label = label;
    }

    /**
     * Get what it asks.
     * 
     * @return The command.
     */
    Command getCommand()
    {
        return command;
    }

    /**
     * Get its text.
     * 
     * @return The text.
     */
    Label getLabel()
    {
        return label;
    }

    /**
     * Give its look.
     * 
     * @param color The color of the plate, the one behind the text.
     * @param inUse Whether it is the one in use.
     */
    void setLook(int color, boolean inUse)
    {
        ground = color;
        used = inUse;
    }

    /**
     * Give its place.
     * 
     * @param left The first column, in pixels.
     * @param top The first line, in pixels.
     * @param plate The width, in pixels.
     */
    void setPlace(float left, float top, float plate)
    {
        x = left;
        y = top;
        width = plate;
    }

    /**
     * Tell whether a point is on the button.
     * 
     * @param pointX The column, in pixels.
     * @param pointY The line, in pixels.
     * @return <code>true</code> if it is.
     */
    boolean contains(double pointX, double pointY)
    {
        return pointX >= x && pointX < x + width && pointY >= y && pointY < y + label.getHeight();
    }

    /**
     * Draw the button.
     * 
     * @param commands The frame.
     * @param shapes Draws the plate.
     */
    void draw(CommandBuffer commands, Shapes shapes)
    {
        shapes.color(ground).fillRectangle(commands, x, y, width, label.getHeight());
        label.draw(commands, x, y);
        if (used)
        {
            shapes.color(FRAME).width(FRAME_WIDTH).rectangle(commands, x, y, width, label.getHeight());
        }
    }
}
