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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.overlay.Fonts;

/**
 * Buttons side by side, on as many lines as they need, that may be hidden.
 */
final class ButtonRow
{
    /** The buttons. */
    private final List<Button> buttons;
    /** The line under them, in pixels. */
    private double bottom;
    /** The space around the buttons, in pixels. */
    private double around;
    /** Whether they are there. */
    private boolean shown;

    /**
     * Create the buttons.
     * 
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param commands What they ask.
     */
    ButtonRow(TextureStore textures, Fonts fonts, List<Command> commands)
    {
        super();
        buttons = createButtons(textures, fonts, commands);
    }

    /**
     * Create buttons.
     * 
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param commands What they ask.
     * @return The buttons, in the order of the commands.
     */
    static List<Button> createButtons(TextureStore textures, Fonts fonts, List<Command> commands)
    {
        final List<Button> buttons = new ArrayList<>();
        commands.forEach(command -> buttons.add(new Button(command, new Label(textures, fonts))));
        return buttons;
    }

    /**
     * Get the buttons.
     * 
     * @return The buttons, from left to right.
     */
    List<Button> getButtons()
    {
        return buttons;
    }

    /**
     * Show or hide the buttons.
     * 
     * @param there <code>true</code> to show them.
     */
    void setShown(boolean there)
    {
        shown = there;
    }

    /**
     * Give the buttons their places, once they have their texts.
     * 
     * @param left The first column, in pixels.
     * @param top The first line, in pixels.
     * @param right The column they do not go over, in pixels.
     * @param space The space between two buttons, in pixels.
     */
    void place(double left, double top, double right, double space)
    {
        double x = left;
        double y = top;
        bottom = top;
        around = space;
        for (final Button button : buttons)
        {
            if (!button.isPresent())
            {
                continue;
            }
            final int width = button.getLabel().getWidth();
            if (x > left && x + width > right)
            {
                x = left;
                y += button.getLabel().getHeight() + space;
            }
            button.setPlace(x, y, width);
            bottom = y + button.getLabel().getHeight() + space;
            x += width + space;
        }
    }

    /**
     * Get the line under the buttons and their space.
     * 
     * @return The line, in pixels.
     */
    double getBottom()
    {
        return bottom;
    }

    /**
     * Find the button at a point.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return What it asks, <code>null</code> if there is none.
     */
    Command find(double x, double y)
    {
        return shown ? Button.find(buttons, x, y) : null;
    }

    /**
     * Tell whether a point is on a button or in the space beside it.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return <code>true</code> if it is.
     */
    boolean isNear(double x, double y)
    {
        return shown && Button.isNear(buttons, x, y, around);
    }

    /**
     * Tell whether a button is there and does nothing now.
     * 
     * @param command Its command.
     * @return <code>true</code> if so.
     */
    boolean isOff(Command command)
    {
        return shown && Button.isOff(buttons, command);
    }

    /**
     * Draw the buttons, if they are there.
     * 
     * @param commands The frame.
     * @param shapes Draws the plates.
     * @param hover The light under the pointer.
     */
    void draw(CommandBuffer commands, Shapes shapes, Hover hover)
    {
        if (shown)
        {
            for (int i = 0; i < buttons.size(); i++)
            {
                if (buttons.get(i).isPresent())
                {
                    buttons.get(i).draw(commands, shapes, hover);
                }
            }
        }
    }

    /**
     * Release the textures.
     */
    void close()
    {
        buttons.forEach(button -> button.getLabel().close());
    }
}
