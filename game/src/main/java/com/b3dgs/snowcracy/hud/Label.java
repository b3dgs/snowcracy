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
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.overlay.Caption;
import com.b3dgs.snowcracy.overlay.Fonts;

/**
 * A text on a plain ground, whose picture is made again only when it changes.
 */
final class Label
{
    /** The textures of the renderer. */
    private final TextureStore textures;
    /** The fonts. */
    private final Fonts fonts;
    /** What is shown, <code>null</code> before the first text. */
    private Look look;
    /** The texture, <code>null</code> before the first text. */
    private Integer texture;
    /** The width, in pixels. */
    private int width;
    /** The height, in pixels. */
    private int height;

    /**
     * Create the label, without text.
     * 
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     */
    Label(TextureStore textures, Fonts fonts)
    {
        super();
        this.textures = textures;
        this.fonts = fonts;
    }

    /**
     * Show a text.
     * 
     * @param lines Its lines.
     * @param size The size of the letters, in pixels.
     * @param ground The color behind it.
     * @param color The color of the letters.
     */
    void show(List<String> lines, int size, int ground, int color)
    {
        final Look next = new Look(List.copyOf(lines), size, ground, color);
        if (!next.equals(look))
        {
            close();
            final Caption caption = new Caption(fonts.bold(), lines, size, ground, color);
            width = caption.getWidth();
            height = caption.getHeight();
            texture = Integer.valueOf(textures.create(width, height, caption.getPixels()));
            look = next;
        }
    }

    /**
     * Draw the text.
     * 
     * @param commands The frame.
     * @param x The first column, in pixels.
     * @param y The first line, in pixels.
     */
    void draw(CommandBuffer commands, float x, float y)
    {
        if (texture != null)
        {
            commands.add(texture.intValue(), 0, 0, width, height).position(x, y);
        }
    }

    /**
     * Get the width.
     * 
     * @return The width, in pixels.
     */
    int getWidth()
    {
        return width;
    }

    /**
     * Get the height.
     * 
     * @return The height, in pixels.
     */
    int getHeight()
    {
        return height;
    }

    /**
     * Release the texture.
     */
    void close()
    {
        if (texture != null)
        {
            textures.release(texture.intValue());
            texture = null;
            look = null;
        }
    }

    /**
     * What a label shows.
     * 
     * @param lines The lines of the text.
     * @param size The size of the letters, in pixels.
     * @param ground The color behind it.
     * @param color The color of the letters.
     */
    private record Look(List<String> lines, int size, int ground, int color)
    {
        // Values only.
    }
}
