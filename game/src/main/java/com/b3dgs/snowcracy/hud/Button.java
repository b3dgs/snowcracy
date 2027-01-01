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
import com.b3dgs.snowcracy.guide.Spot;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.Grade;

/**
 * A button: an icon and a text on a plate, with a frame around it when it is the one in use.
 */
final class Button
{
    /** The color of the frame. */
    static final int FRAME = 0xFFFFC61E;
    /** The width of the frame, in pixels. */
    static final float FRAME_WIDTH = 3;

    /** What it asks. */
    private final Command command;
    /** Its text. */
    private final Label label;
    /** The color of the plate. */
    private int ground;
    /** Whether it is the one in use. */
    private boolean used;
    /** Whether it does something now. */
    private boolean on = true;
    /** Whether it is there. */
    private boolean present = true;
    /** The first column, in pixels. */
    private double x;
    /** The first line, in pixels. */
    private double y;
    /** The width, in pixels. */
    private double width;

    /**
     * Place buttons one under the other at the right of the frame, all as wide as the widest one.
     * 
     * @param buttons The buttons.
     * @param right The width of the frame, in pixels.
     * @param size The size of the letters, which is the space at the right of the buttons, in pixels.
     * @param first The line of the first button, in pixels.
     * @param space The space between two buttons, in pixels.
     * @return The first column of the buttons, in pixels.
     */
    static double stack(List<Button> buttons, int right, int size, double first, double space)
    {
        final int widest = buttons.stream().mapToInt(button -> button.getLabel().getWidth()).max().orElse(0);
        final double left = (double) right - widest - size;
        double top = first;
        for (final Button button : buttons)
        {
            button.setPlace(left, top, widest);
            top += button.getLabel().getHeight() + space;
        }
        return left;
    }

    /**
     * Get the line of the first of the buttons one under the other: nearer to the edge where the frame is too low.
     * 
     * @param buttons The buttons.
     * @param size The size of the letters, which is the space wanted over the buttons, in pixels.
     * @param height The height of the frame, in pixels.
     * @return The line, in pixels.
     */
    static double getTop(List<Button> buttons, int size, int height)
    {
        return Maths.clamp(height - getBottom(buttons, 0, 0), 0, size);
    }

    /**
     * Get the space between buttons one under the other: less than wanted where the frame is too low for it.
     * 
     * @param buttons The buttons.
     * @param first The line of the first button, in pixels.
     * @param space The space wanted between two buttons, in pixels.
     * @param height The height of the frame, in pixels.
     * @return The space, in pixels.
     */
    static double getGap(List<Button> buttons, double first, double space, int height)
    {
        final double left = height - getBottom(buttons, first, 0);
        return Maths.clamp(left / buttons.size(), 0, space);
    }

    /**
     * Get the line under buttons one under the other.
     * 
     * @param buttons The buttons.
     * @param first The line of the first button, in pixels.
     * @param space The space under each button, in pixels.
     * @return The line, in pixels.
     */
    static double getBottom(List<Button> buttons, double first, double space)
    {
        double bottom = first;
        for (final Button button : buttons)
        {
            bottom += button.getLabel().getHeight() + space;
        }
        return bottom;
    }

    /**
     * Tell whether a button is there and does nothing now.
     * 
     * @param buttons The buttons.
     * @param command Its command.
     * @return <code>true</code> if so.
     */
    static boolean isOff(List<Button> buttons, Command command)
    {
        for (final Button button : buttons)
        {
            if (button.command == command && button.present && !button.on)
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Tell whether a point is on a button or in the space beside it.
     * 
     * @param buttons The buttons.
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @param space The space around each button, in pixels.
     * @return <code>true</code> if it is.
     */
    static boolean isNear(List<Button> buttons, double x, double y, double space)
    {
        for (final Button button : buttons)
        {
            final boolean across = x >= button.x - space && x < button.x + button.width + space;
            final double bottom = button.y + button.label.getHeight() + space;
            if (button.present && across && y >= button.y - space && y < bottom)
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Find the button at a point.
     * 
     * @param buttons The buttons.
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return What it asks, <code>null</code> if there is none.
     */
    static Command find(List<Button> buttons, double x, double y)
    {
        for (int i = 0; i < buttons.size(); i++)
        {
            if (buttons.get(i).contains(x, y))
            {
                return buttons.get(i).getCommand();
            }
        }
        return null;
    }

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
     * Tell whether it does something now: the light of the pointer is only on such a button.
     * 
     * @param active <code>true</code> if it does.
     */
    void setOn(boolean active)
    {
        on = active;
    }

    /**
     * Show or hide it.
     * 
     * @param there <code>true</code> to show it.
     */
    void setPresent(boolean there)
    {
        present = there;
    }

    /**
     * Tell whether it is there.
     * 
     * @return <code>true</code> if it is.
     */
    boolean isPresent()
    {
        return present;
    }

    /**
     * Give its place.
     * 
     * @param left The first column, in pixels.
     * @param top The first line, in pixels.
     * @param plate The width, in pixels.
     */
    void setPlace(double left, double top, double plate)
    {
        x = left;
        y = top;
        width = plate;
    }

    /**
     * Get its place.
     * 
     * @return The place.
     */
    Spot getSpot()
    {
        return new Spot(x, y, width, label.getHeight());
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
        final boolean across = pointX >= x && pointX < x + width;
        return present && across && pointY >= y && pointY < y + label.getHeight();
    }

    /**
     * Draw the button.
     * 
     * @param commands The frame.
     * @param shapes Draws the plate.
     * @param hover The light under the pointer.
     */
    void draw(CommandBuffer commands, Shapes shapes, Hover hover)
    {
        final float left = (float) x;
        final float top = (float) y;
        final float height = (float) label.getHeight();
        shapes.color(ground).fillRectangle(commands, left, top, (float) width, height);
        label.draw(commands, left, top);
        if (on)
        {
            hover.draw(commands, shapes, x, y, width, height);
        }
        if (used)
        {
            // A yellow frame is not seen around the yellow plate of the ski routes.
            shapes.color(ground == Grade.ROUTE.getColor() ? Hud.PLATE : FRAME)
                  .width(FRAME_WIDTH)
                  .rectangle(commands, left, top, (float) width, height);
        }
    }
}
