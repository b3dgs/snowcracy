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
 * The panel that tells what the player can do, with the button that hides it at its left. What the player asked and
 * what warns the player cannot be hidden: this button is not there then.
 */
final class InfoPanel
{
    /** The text. */
    private final Label label;
    /** Hides it. */
    private final Fold fold = new Fold(Command.FOLD_PANEL);
    /** The first column, in pixels. */
    private double x;
    /** The first line, in pixels. */
    private double y;
    /** The side of the button, in pixels. */
    private double side;
    /** The space beside the button, in pixels. */
    private double space;

    /**
     * Create the panel.
     * 
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     */
    InfoPanel(TextureStore textures, Fonts fonts)
    {
        super();
        label = new Label(textures, fonts);
    }

    /**
     * Show a text.
     * 
     * @param lines The lines.
     * @param size The size of the letters, in pixels.
     * @param urgent Whether it cannot be hidden.
     * @param folded Whether the player hides it.
     */
    void show(List<String> lines, int size, boolean urgent, boolean folded)
    {
        label.show(lines, size, Hud.PLATE, Hud.TEXT);
        side = Fold.getSide(size);
        space = Hud.getSpace(size);
        fold.setPresent(!urgent);
        fold.setFolded(!urgent && folded);
    }

    /**
     * Set the place, once shown.
     * 
     * @param left The first column, in pixels.
     * @param top The first line, in pixels.
     */
    void setPlace(double left, double top)
    {
        x = left;
        y = top;
        fold.setPlace(left, top, side);
    }

    /**
     * Tell whether the text is hidden.
     * 
     * @return <code>true</code> if only the button is there.
     */
    boolean isFolded()
    {
        return fold.isFolded();
    }

    /**
     * Get the column after the last one.
     * 
     * @return The column, in pixels.
     */
    double getRight()
    {
        return isFolded() ? x + side : getTextX() + label.getWidth();
    }

    /**
     * Get the height.
     * 
     * @return The height, in pixels.
     */
    double getHeight()
    {
        return isFolded() ? side : Math.max(side, label.getHeight());
    }

    /**
     * Get the first column of the text.
     * 
     * @return The column, in pixels.
     */
    private double getTextX()
    {
        return x + (fold.isPresent() ? side + space : 0);
    }

    /**
     * Find the button at a point.
     * 
     * @param column The column, in pixels.
     * @param line The line, in pixels.
     * @return What it asks, <code>null</code> if it is elsewhere.
     */
    Command find(double column, double line)
    {
        return fold.find(column, line);
    }

    /**
     * Tell whether a point is on the text.
     * 
     * @param column The column, in pixels.
     * @param line The line, in pixels.
     * @return <code>true</code> if it is.
     */
    boolean contains(double column, double line)
    {
        final boolean across = column >= getTextX() && column < getRight();
        return !isFolded() && across && line >= y && line < y + label.getHeight();
    }

    /**
     * Draw the panel and its button.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param hover The light under the pointer.
     */
    void draw(CommandBuffer commands, Shapes shapes, Hover hover)
    {
        fold.draw(commands, shapes, hover);
        if (!isFolded())
        {
            label.draw(commands, (float) getTextX(), (float) y);
        }
    }

    /**
     * Release the texture.
     */
    void close()
    {
        label.close();
    }
}
