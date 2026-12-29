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
package com.b3dgs.snowcracy.scene;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.overlay.Caption;

/**
 * A text in the middle of the frame, with three dots under it that take turns while something loads.
 */
final class Notice
{
    /** The color of a dot at rest. */
    private static final int REST = 0xFF6FB4DE;
    /** The color of the dot whose turn it is. */
    private static final int ACTIVE = 0xFFFFFFFF;
    /** The number of dots. */
    private static final int DOTS = 3;
    /** The turns per second. */
    private static final double SPEED = 3;
    /** The space between two dots, in shares of the height. */
    private static final double SPACE = 0.2;
    /** The radius of a dot, in shares of the height. */
    private static final double RADIUS = 0.05;
    /** The line of the dots, in shares of the height. */
    private static final double LINE = 0.75;

    /** The textures of the renderer. */
    private final TextureStore textures;
    /** The texture of the text. */
    private final int texture;
    /** The width, in pixels. */
    private final int width;
    /** The height, in pixels. */
    private final int height;

    /**
     * Create the notice.
     * 
     * @param textures The textures of the renderer.
     * @param caption The text.
     */
    Notice(TextureStore textures, Caption caption)
    {
        super();
        this.textures = textures;
        width = caption.getWidth();
        height = caption.getHeight();
        texture = textures.create(width, height, caption.getPixels());
    }

    /**
     * Draw the text, and the dots while something loads.
     * 
     * @param commands The frame.
     * @param shapes Draws the dots.
     * @param time The time, in seconds, negative to draw no dot.
     */
    void draw(CommandBuffer commands, Shapes shapes, double time)
    {
        final int x = (commands.getLogicalWidth() - width) / 2;
        final int y = (commands.getLogicalHeight() - height) / 2;
        commands.add(texture, 0, 0, width, height).position((float) x, (float) y);
        if (time >= 0)
        {
            final int turn = (int) (time * SPEED) % DOTS;
            for (int i = 0; i < DOTS; i++)
            {
                shapes.color(i == turn ? ACTIVE : REST)
                      .fillCircle(commands,
                                  (float) (x + width / 2.0 + (i - 1) * SPACE * height),
                                  (float) (y + LINE * height),
                                  (float) (RADIUS * height));
            }
        }
    }

    /**
     * Release the texture.
     */
    void close()
    {
        textures.release(texture);
    }
}
